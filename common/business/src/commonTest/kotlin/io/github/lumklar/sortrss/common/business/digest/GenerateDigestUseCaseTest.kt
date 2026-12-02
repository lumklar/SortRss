package io.github.lumklar.sortrss.common.business.digest

import io.github.lumklar.sortrss.common.business.ranking.KeywordRankingStrategy
import io.github.lumklar.sortrss.common.domain.model.article.Article
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSource
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceConnectionDetails
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.model.digest.Digest
import io.github.lumklar.sortrss.common.domain.model.digest.DigestRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterest
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.shared.enums.DataSourceType
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class GenerateDigestUseCaseTest {
    private val now: Instant = Clock.System.now()
    private val dsId = DataSourceId(Uuid.parse("11111111-1111-4111-8111-111111111111"))
    private val userId = UserId(Uuid.parse("22222222-2222-4222-8222-222222222222"))

    private class FakeDetails : DataSourceConnectionDetails {
        override val type = DataSourceType.FEVER_API
        override val identityKey = "fever:test"
    }

    private fun dataSource(): DataSource = DataSource.reconstruct(
        id = dsId,
        userId = userId,
        type = DataSourceType.FEVER_API,
        name = "test",
        connectionDetails = FakeDetails(),
        accessKey = "key"
    )

    private fun article(n: Int, receivedAt: Instant): Article = Article.create(
        id = ArticleId(Uuid.parse("33333333-3333-4333-8333-${n.toString().padStart(12, '0')}")),
        title = "文章 $n",
        link = "https://example.com/$n",
        publishedAt = receivedAt,
        receivedAt = receivedAt
    )

    private class InMemoryArticleRepo(private val articles: MutableList<Article>) : ArticleRepository {
        override fun save(article: Article): Article = article.also { articles.add(it) }
        override fun findById(id: ArticleId) = articles.find { it.id == id }
        override fun findByGuid(guid: String) = articles.find { it.guid == guid }
        override fun findAllByIds(ids: List<ArticleId>) = articles.filter { it.id in ids }
        override fun delete(id: ArticleId) { articles.removeAll { it.id == id } }
        override fun findByFingerprint(fingerprint: String) = articles.find { it.fingerprint == fingerprint }
        override fun findAllByReceivedAtBetween(from: Instant, to: Instant) =
            articles.filter { it.receivedAt >= from && it.receivedAt <= to }
    }

    private class StubKeywordRepo : ArticleKeywordRepository {
        override fun replaceForArticle(articleId: ArticleId, keywords: List<ArticleKeyword>) = Unit
        override fun findAllByArticleIds(ids: List<ArticleId>) = ids.map { ArticleKeyword(it, "kotlin", 3, "1.0") }
    }

    private class StubInterestRepo : UserKeywordInterestRepository {
        override fun findAllByUserId(userId: UserId) = listOf(UserKeywordInterest(userId, "kotlin", 5))
        override fun addWeights(userId: UserId, increments: Map<String, Int>) = Unit
    }

    private class StubDigestRepo : DigestRepository {
        var saved: Digest? = null
        override fun save(digest: Digest): Digest = digest.also { saved = it }
        override fun findById(id: io.github.lumklar.sortrss.common.domain.model.digest.DigestId) = saved
        override fun findLatestByDataSourceId(dataSourceId: DataSourceId) = saved
    }

    private class FixedPolicy : DigestSchedulePolicy {
        override fun intervalFor(dataSourceId: DataSourceId): Duration = Duration.parse("1h")
    }

    private class NumberedDigestIdGenerator : IdGenerator<io.github.lumklar.sortrss.common.domain.model.digest.DigestId> {
        override fun next() = io.github.lumklar.sortrss.common.domain.model.digest.DigestId(
            Uuid.parse("44444444-4444-4444-8444-444444444444")
        )
    }

    private fun useCase(articleRepo: ArticleRepository, digestRepo: DigestRepository) = GenerateDigestUseCase(
        dataSourceRepository = object : DataSourceRepository {
            override fun save(dataSource: DataSource) = dataSource
            override fun findById(id: DataSourceId) = dataSource()
            override fun findByAccessKey(accessKey: String) = null
            override fun findByConnectionDetails(details: DataSourceConnectionDetails) = dataSource()
            override fun existsByConnectionDetails(details: DataSourceConnectionDetails) = false
            override fun findAll() = listOf(dataSource())
            override fun findByUserId(userId: UserId) = listOf(dataSource())
            override fun delete(dataSource: DataSource) = Unit
        },
        articleRepository = articleRepo,
        articleKeywordRepository = StubKeywordRepo(),
        interestRepository = StubInterestRepo(),
        digestRepository = digestRepo,
        rankingStrategy = KeywordRankingStrategy(),
        schedulePolicy = FixedPolicy(),
        digestIdGenerator = NumberedDigestIdGenerator()
    )

    @Test
    fun `窗口内文章生成带 reasons 的 Digest`() = runBlocking {
        val inWindow = article(1, now - 1800.seconds)
        val articleRepo = InMemoryArticleRepo(mutableListOf(inWindow))
        val digestRepo = StubDigestRepo()

        val result = useCase(articleRepo, digestRepo)(dsId)

        assertEquals(1, result.candidateCount)
        assertEquals(1, result.entryCount)
        assertEquals("keyword", result.strategyName)
        val digest = digestRepo.saved!!
        assertEquals(userId, digest.userId)
        assertEquals(dsId, digest.dataSourceId)
        assertTrue(digest.entries.first().reasons.isNotEmpty())
        assertTrue(digest.windowStart <= inWindow.receivedAt && inWindow.receivedAt <= digest.windowEnd)
    }

    @Test
    fun `窗口外文章不进入 Digest`() = runBlocking {
        val stale = article(2, now - 7200.seconds)
        val articleRepo = InMemoryArticleRepo(mutableListOf(stale))
        val digestRepo = StubDigestRepo()

        val result = useCase(articleRepo, digestRepo)(dsId)

        assertEquals(0, result.candidateCount)
        assertEquals(null, result.digestId)
        assertEquals(null, digestRepo.saved, "空窗口不落库，避免空 Digest 占住周期")
    }

    @Test
    fun `同一文章重复关联只保留一条`() = runBlocking {
        val a = article(3, now - 60.seconds)
        val articleRepo = InMemoryArticleRepo(mutableListOf(a, a))
        val digestRepo = StubDigestRepo()

        val result = useCase(articleRepo, digestRepo)(dsId)

        assertEquals(1, result.candidateCount)
        assertEquals(1, digestRepo.saved!!.entries.size)
    }
}
