package io.github.lumklar.sortrss.common.business.sync

import io.github.lumklar.sortrss.common.domain.model.article.Article
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceFeedSubscription
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceFeedSubscriptionRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceNotFoundException
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.model.feed.Feed
import io.github.lumklar.sortrss.common.domain.model.feed.FeedArticle
import io.github.lumklar.sortrss.common.domain.model.feed.FeedId
import io.github.lumklar.sortrss.common.domain.model.feed.FeedRepository
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.FeedServiceFactory
import kotlin.time.Clock
import kotlin.time.Instant

/** 单源同步结果，便于调度器记录与观测。 */
data class SyncDataSourceResult(
    val dataSourceId: DataSourceId,
    val feedsDiscovered: Int,
    val articlesCreated: Int,
    val articlesSkippedDuplicate: Int,
    val articlesFailed: Int,
    val finishedAt: Instant
)

/**
 * 按数据源同步 Fever 内容并去重入库（阶段 2 核心用例，放在 common/business）。
 *
 * 流程：读凭证 → FeedService.getFeeds/getItems → 复用/建 Feed 与订阅 →
 * 指纹判重 → 建 Article + 关键词一次入库 → 建 FeedArticle 关联 → markSynced。
 *
 * 并发保证：**单源同步串行**（调度器按 dataSourceId 加锁 / 应用层幂等），
 * 本用例不自行加分布式锁；重复调用对同一批数据不会产生重复 Article。
 */
class SyncDataSourceUseCase(
    private val dataSourceRepository: DataSourceRepository,
    private val feedRepository: FeedRepository,
    private val articleRepository: ArticleRepository,
    private val articleKeywordRepository: ArticleKeywordRepository,
    private val subscriptionRepository: DataSourceFeedSubscriptionRepository,
    private val feedServiceFactory: FeedServiceFactory,
    private val fingerprintStrategy: ArticleFingerprintStrategy,
    private val keywordExtractor: ArticleKeywordExtractor,
    private val articleIdGenerator: IdGenerator<ArticleId>,
    private val feedIdGenerator: IdGenerator<FeedId>,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(dataSourceId: DataSourceId): SyncDataSourceResult {
        val dataSource = dataSourceRepository.findById(dataSourceId)
            ?: throw DataSourceNotFoundException("数据源不存在: ${dataSourceId.value}")

        val service = feedServiceFactory.create(dataSource.connectionDetails)
        val now = clock.now()

        // 1) 订阅源：远端 id → 本地 Feed（按 feedUrl 全局复用）
        val remoteFeeds = service.getFeeds()
        val localFeedByRemoteId = mutableMapOf<String, Feed>()
        val existingSubscriptions = subscriptionRepository.findByDataSourceId(dataSourceId)
            .associateBy { it.sourceFeedId }

        remoteFeeds.forEach { remote ->
            val feedUrl = remote.feedUrl?.takeIf { it.isNotBlank() } ?: return@forEach
            val local = feedRepository.findByFeedUrl(feedUrl) ?: feedRepository.save(
                Feed.create(
                    id = feedIdGenerator.next(),
                    feedUrl = feedUrl,
                    title = remote.name?.takeIf { it.isNotBlank() } ?: feedUrl,
                    siteUrl = remote.siteUrl,
                    iconUrl = remote.iconUrl,
                    sourceType = dataSource.type
                )
            )
            localFeedByRemoteId[remote.id] = local

            if (!existingSubscriptions.containsKey(remote.id)) {
                subscriptionRepository.save(
                    DataSourceFeedSubscription.create(
                        dataSourceId = dataSourceId,
                        feedId = local.id,
                        remoteId = remote.id,
                        customTitle = remote.name
                    )
                )
            }
        }

        // 2) 文章：指纹判重 → 入库 + 关键词 + 关联
        val items = service.getItems()
        var created = 0
        var skipped = 0
        var failed = 0

        items.forEach { item ->
            val link = item.link?.takeIf { it.isNotBlank() }
            if (link == null || item.title.isBlank()) {
                failed++ // Article 契约要求 title/link 非空
                return@forEach
            }

            val fingerprint = fingerprintStrategy.fingerprint(item.title, link, item.content)
            if (articleRepository.findByFingerprint(fingerprint) != null) {
                // 跨批次幂等：已入库则跳过（不更新 receivedAt，避免重复进入 Digest 窗口）
                skipped++
                return@forEach
            }

            val article = Article.create(
                id = articleIdGenerator.next(),
                title = item.title,
                author = item.author,
                content = item.content,
                link = link,
                publishedAt = Instant.fromEpochSeconds(item.createdAt),
                guid = item.id.takeIf { it.isNotBlank() },
                fingerprint = fingerprint,
                receivedAt = now
            )
            val saved = articleRepository.save(article)

            val keywords = keywordExtractor.extract(saved.title, null, saved.content)
            if (keywords.isNotEmpty()) {
                articleKeywordRepository.replaceForArticle(
                    saved.id,
                    keywords.map { ArticleKeyword(saved.id, it.word, it.weight, keywordExtractor.version) }
                )
            }

            localFeedByRemoteId[item.feedId]?.let { localFeed ->
                feedRepository.addArticle(
                    FeedArticle(
                        feedId = localFeed.id,
                        articleId = saved.id,
                        sourceArticleId = item.id
                    )
                )
            }
            created++
        }

        dataSource.markSyncCompleted(now)
        dataSourceRepository.save(dataSource)

        return SyncDataSourceResult(
            dataSourceId = dataSourceId,
            feedsDiscovered = remoteFeeds.size,
            articlesCreated = created,
            articlesSkippedDuplicate = skipped,
            articlesFailed = failed,
            finishedAt = now
        )
    }
}
