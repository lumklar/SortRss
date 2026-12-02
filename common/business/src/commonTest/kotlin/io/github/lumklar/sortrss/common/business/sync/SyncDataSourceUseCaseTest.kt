package io.github.lumklar.sortrss.common.business.sync

import io.github.lumklar.sortrss.common.business.fingerprint.DefaultArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.business.keyword.DefaultArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.model.article.Article
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSource
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceConnectionDetails
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceFeedSubscription
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceFeedSubscriptionRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceNotFoundException
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.model.feed.Feed as DomainFeed
import io.github.lumklar.sortrss.common.domain.model.feed.FeedArticle
import io.github.lumklar.sortrss.common.domain.model.feed.FeedId
import io.github.lumklar.sortrss.common.domain.model.feed.FeedRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.Favicon
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.Feed as RemoteFeed
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.FeedService
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.FeedServiceFactory
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.Item
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.Link
import io.github.lumklar.sortrss.common.domain.shared.enums.DataSourceType
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SyncDataSourceUseCaseTest {
    private val dsId = DataSourceId(Uuid.parse("11111111-1111-4111-8111-111111111111"))
    private val userId = UserId(Uuid.parse("22222222-2222-4222-8222-222222222222"))

    private class FakeDetails : DataSourceConnectionDetails {
        override val type = DataSourceType.FEVER_API
        override val identityKey = "fever:test"
    }

    private class NumberedIdGenerator<T>(private val wrap: (Uuid) -> T) : IdGenerator<T> {
        private var n = 0
        override fun next(): T {
            n++
            return wrap(Uuid.parse("33333333-3333-4333-8333-${n.toString().padStart(12, '0')}"))
        }
    }

    private class FakeFeedService(var items: List<Item>) : FeedService {
        override suspend fun validateConnection() {}
        override suspend fun getFeeds() = listOf(
            RemoteFeed(
                id = "remote-feed-1",
                name = "测试源",
                siteUrl = "https://example.com",
                feedUrl = "https://example.com/feed.xml",
                lastUpdated = null,
                iconUrl = null
            )
        )
        override suspend fun getGroups() = emptyList<io.github.lumklar.sortrss.common.domain.shared.ability.datasource.Group>()
        override suspend fun getItems(sinceId: Long?, maxId: Long?, withIds: List<String>?) = items
        override suspend fun getUnreadItemIds() = emptyList<String>()
        override suspend fun getSavedItemIds() = emptyList<String>()
        override suspend fun getFavicons(): List<Favicon>? = null
        override suspend fun markItemAsRead(itemId: String) {}
        override suspend fun saveItem(itemId: String) {}
        override suspend fun unsaveItem(itemId: String) {}
        override suspend fun markFeedAsRead(feedId: String, before: Long) {}
        override suspend fun markGroupAsRead(groupId: String, before: Long) {}
        override suspend fun unreadRecentlyRead() {}
        override suspend fun getLinks(offset: Int?, range: Int?, page: Int?) = emptyList<Link>()
    }

    private class InMemoryArticleRepo : ArticleRepository {
        val all = mutableMapOf<ArticleId, Article>()
        override fun save(article: Article): Article { all[article.id] = article; return article }
        override fun findById(id: ArticleId) = all[id]
        override fun findByGuid(guid: String) = all.values.firstOrNull { it.guid == guid }
        override fun findAllByIds(ids: List<ArticleId>) = ids.mapNotNull { all[it] }
        override fun delete(id: ArticleId) { all.remove(id) }
        override fun findByFingerprint(fingerprint: String) = all.values.firstOrNull { it.fingerprint == fingerprint }
        override fun findAllByReceivedAtBetween(from: Instant, to: Instant) = all.values.filter { it.receivedAt in from..to }
    }

    private class InMemoryFeedRepo : FeedRepository {
        val feeds = mutableMapOf<FeedId, DomainFeed>()
        val links = mutableListOf<FeedArticle>()
        override fun save(feed: DomainFeed): DomainFeed { feeds[feed.id] = feed; return feed }
        override fun findById(id: FeedId) = feeds[id]
        override fun delete(feed: DomainFeed) { feeds.remove(feed.id) }
        override fun existsByFeedUrl(feedUrl: String) = feeds.values.any { it.feedUrl == feedUrl }
        override fun findByFeedUrl(feedUrl: String) = feeds.values.firstOrNull { it.feedUrl == feedUrl }
        override fun addArticle(feedArticle: FeedArticle) { links += feedArticle }
        override fun removeArticle(feedArticle: FeedArticle) { links -= feedArticle }
        override fun findArticleIdsByFeedId(feedId: FeedId) = links.filter { it.feedId == feedId }.map { it.articleId }
    }

    private class InMemoryKeywordRepo : ArticleKeywordRepository {
        val all = mutableListOf<ArticleKeyword>()
        override fun replaceForArticle(articleId: ArticleId, keywords: List<ArticleKeyword>) {
            all.removeAll { it.articleId == articleId }
            all += keywords
        }
        override fun findAllByArticleIds(ids: List<ArticleId>) = all.filter { it.articleId in ids }
    }

    private class InMemorySubscriptionRepo : DataSourceFeedSubscriptionRepository {
        val all = mutableListOf<DataSourceFeedSubscription>()
        override fun save(subscription: DataSourceFeedSubscription): DataSourceFeedSubscription {
            all.removeAll { it.dataSourceId == subscription.dataSourceId && it.feedId == subscription.feedId }
            all += subscription
            return subscription
        }
        override fun findByDataSourceId(dataSourceId: DataSourceId) = all.filter { it.dataSourceId == dataSourceId }
        override fun findByFeedId(feedId: FeedId) = all.filter { it.feedId == feedId }
    }

    private fun buildUseCase(
        articles: InMemoryArticleRepo,
        feeds: InMemoryFeedRepo,
        keywords: InMemoryKeywordRepo,
        subscriptions: InMemorySubscriptionRepo,
        service: FakeFeedService,
        dataSources: MutableMap<DataSourceId, DataSource>
    ): Pair<SyncDataSourceUseCase, DataSourceRepository> {
        val dsRepo = object : DataSourceRepository {
            override fun save(dataSource: DataSource): DataSource { dataSources[dataSource.id] = dataSource; return dataSource }
            override fun findById(id: DataSourceId) = dataSources[id]
            override fun findByUserId(userId: UserId) = dataSources.values.filter { it.userId == userId }
            override fun findAll() = dataSources.values.toList()
            override fun findByConnectionDetails(details: DataSourceConnectionDetails) = dataSources.values.firstOrNull { it.connectionDetails.identityKey == details.identityKey }
            override fun findByAccessKey(accessKey: String) = dataSources.values.firstOrNull { it.accessKey == accessKey }
            override fun existsByConnectionDetails(details: DataSourceConnectionDetails) = findByConnectionDetails(details) != null
            override fun delete(dataSource: DataSource) { dataSources.remove(dataSource.id) }
        }
        val factory = object : FeedServiceFactory {
            override fun create(connectionDetails: DataSourceConnectionDetails): FeedService = service
        }
        return SyncDataSourceUseCase(
            dataSourceRepository = dsRepo,
            feedRepository = feeds,
            articleRepository = articles,
            articleKeywordRepository = keywords,
            subscriptionRepository = subscriptions,
            feedServiceFactory = factory,
            fingerprintStrategy = DefaultArticleFingerprintStrategy(),
            keywordExtractor = DefaultArticleKeywordExtractor(),
            articleIdGenerator = NumberedIdGenerator { ArticleId(it) },
            feedIdGenerator = NumberedIdGenerator { FeedId(it) }
        ) to dsRepo
    }

    private fun item(id: String, title: String, link: String, created: Long) = Item(
        id = id, feedId = "remote-feed-1", title = title, author = null,
        content = "<p>$title body kotlin kotlin</p>", link = link,
        isRead = false, isStarred = false, createdAt = created
    )

    @Test
    fun `first sync creates articles and keywords`() = runBlocking {
        val articles = InMemoryArticleRepo()
        val feeds = InMemoryFeedRepo()
        val keywords = InMemoryKeywordRepo()
        val subscriptions = InMemorySubscriptionRepo()
        val service = FakeFeedService(listOf(item("1", "第一篇", "https://example.com/p/1", 1000)))
        val ds = DataSource.reconstruct(
            id = dsId, userId = userId, type = DataSourceType.FEVER_API, name = "测试",
            connectionDetails = FakeDetails(), accessKey = "key"
        )
        val (useCase, dsRepo) = buildUseCase(articles, feeds, keywords, subscriptions, service, mutableMapOf(dsId to ds))

        val result = useCase(dsId)

        assertEquals(1, result.articlesCreated)
        assertEquals(1, articles.all.size)
        assertEquals(1, feeds.links.size)
        assertTrue(keywords.all.isNotEmpty(), "关键词应入库")
        assertTrue(dsRepo.findById(dsId)!!.lastSyncTime != null, "同步后应记录 lastSyncTime")
    }

    @Test
    fun `second sync skips same fingerprint across batches`() = runBlocking {
        val articles = InMemoryArticleRepo()
        val feeds = InMemoryFeedRepo()
        val keywords = InMemoryKeywordRepo()
        val subscriptions = InMemorySubscriptionRepo()
        val service = FakeFeedService(listOf(item("1", "第一篇", "https://example.com/p/1", 1000)))
        val ds = DataSource.reconstruct(
            id = dsId, userId = userId, type = DataSourceType.FEVER_API, name = "测试",
            connectionDetails = FakeDetails(), accessKey = "key"
        )
        val (useCase, _) = buildUseCase(articles, feeds, keywords, subscriptions, service, mutableMapOf(dsId to ds))

        useCase(dsId)
        // 第二批：同一 link，标题与 feed 内 id 都变了（追踪参数差异）
        service.items = listOf(item("2", "不同标题", "https://example.com/p/1?utm_source=x", 2000))
        val second = useCase(dsId)

        assertEquals(0, second.articlesCreated)
        assertEquals(1, second.articlesSkippedDuplicate)
        assertEquals(1, articles.all.size, "跨批次不应重复入库")
    }

    @Test
    fun `missing datasource throws`() = runBlocking {
        val (useCase, _) = buildUseCase(
            InMemoryArticleRepo(), InMemoryFeedRepo(), InMemoryKeywordRepo(), InMemorySubscriptionRepo(),
            FakeFeedService(emptyList()), mutableMapOf()
        )
        var thrown = false
        try { useCase(dsId) } catch (_: DataSourceNotFoundException) { thrown = true }
        assertTrue(thrown)
    }
}
