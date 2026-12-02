package io.github.lumklar.sortrss.common.business.digest

import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceNotFoundException
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.model.digest.Digest
import io.github.lumklar.sortrss.common.domain.model.digest.DigestEntry
import io.github.lumklar.sortrss.common.domain.model.digest.DigestId
import io.github.lumklar.sortrss.common.domain.model.digest.DigestRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleRankingStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.RankingContext
import kotlin.time.Clock
import kotlin.time.Instant

/** 单次 Digest 生成结果，便于调度与观测。 */
data class GenerateDigestResult(
    /** 空窗口时不生成 Digest，此字段为 null。 */
    val digestId: DigestId?,
    val dataSourceId: DataSourceId,
    val candidateCount: Int,
    val entryCount: Int,
    val strategyName: String,
    val generatedAt: Instant
)

/**
 * 按数据源生成 Digest（阶段 3 核心用例，放 common/business）。
 *
 * 流程：读数据源（含 userId）→ 按 receivedAt 取窗口文章 → 批量取 ArticleKeyword（不 N+1）
 * → distinctBy(articleId)（D11，入库已去重，这里只防御）→ 策略排序 → 组 entry → 入库。
 *
 * 去重策略不独立存在：指纹在入库阶段完成，聚合阶段不做二次语义去重。
 */
class GenerateDigestUseCase(
    private val dataSourceRepository: DataSourceRepository,
    private val articleRepository: ArticleRepository,
    private val articleKeywordRepository: ArticleKeywordRepository,
    private val interestRepository: UserKeywordInterestRepository,
    private val digestRepository: DigestRepository,
    private val rankingStrategy: ArticleRankingStrategy,
    private val schedulePolicy: DigestSchedulePolicy,
    private val digestIdGenerator: IdGenerator<DigestId>,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(dataSourceId: DataSourceId): GenerateDigestResult {
        val dataSource = dataSourceRepository.findById(dataSourceId)
            ?: throw DataSourceNotFoundException("数据源不存在: ${dataSourceId.value}")

        val now = clock.now()
        val interval = schedulePolicy.intervalFor(dataSourceId)
        val windowStart = now - interval
        val windowEnd = now

        // 1) 窗口文章（receivedAt 为入库时间，D2）；按 id 去重防重复 Feed 关联
        val articles = articleRepository.findAllByReceivedAtBetween(windowStart, windowEnd)
            .distinctBy { it.id }

        // 首轮启动时 Digest tick 可能先于同步完成；空窗口不落库，让下一个 tick 重试，
        // 否则一份空 Digest 会占住 createdAt，导致 1 个周期内不再重生成。
        if (articles.isEmpty()) {
            return GenerateDigestResult(
                digestId = null,
                dataSourceId = dataSourceId,
                candidateCount = 0,
                entryCount = 0,
                strategyName = rankingStrategy.name,
                generatedAt = now
            )
        }

        // 2) 批量关键词 + 用户热度，一次查询避免 N+1
        val keywordsByArticle = if (articles.isEmpty()) {
            emptyMap()
        } else {
            articleKeywordRepository.findAllByArticleIds(articles.map { it.id })
                .groupBy { it.articleId }
        }
        val interests = interestRepository.findAllByUserId(dataSource.userId)
            .associate { it.keyword to it.weight }

        // 3) 可插拔排序（本期关键词，未来 AI 直接替换 Bean）
        val ranked = rankingStrategy.rank(
            RankingContext(
                articles = articles,
                keywordsByArticle = keywordsByArticle,
                userInterests = interests,
                windowStart = windowStart,
                windowEnd = windowEnd
            )
        )

        val entries = ranked.map { r ->
            DigestEntry(
                articleId = r.article.id,
                titleSnapshot = r.article.title,
                linkSnapshot = r.article.link,
                publishedAt = r.article.publishedAt,
                score = r.score,
                reasons = r.reasons
            )
        }

        val digest = Digest.create(
            id = digestIdGenerator.next(),
            dataSourceId = dataSourceId,
            userId = dataSource.userId,
            windowStart = windowStart,
            windowEnd = windowEnd,
            strategyName = rankingStrategy.name,
            strategyVersion = rankingStrategy.version,
            entries = entries,
            createdAt = now
        )
        digestRepository.save(digest)

        return GenerateDigestResult(
            digestId = digest.id,
            dataSourceId = dataSourceId,
            candidateCount = articles.size,
            entryCount = entries.size,
            strategyName = rankingStrategy.name,
            generatedAt = now
        )
    }
}
