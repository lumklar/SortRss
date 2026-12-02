package io.github.lumklar.sortrss.common.business.reading

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventRepository
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventType
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleState
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleStateRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.common.domain.service.ReadingCompletionPolicy
import io.github.lumklar.sortrss.common.domain.service.ReadingConfidence
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ReadingCompletionPolicyTest {
    private val now: Instant = Clock.System.now()
    private val userId = UserId(Uuid.parse("11111111-1111-4111-8111-111111111111"))
    private val articleId = ArticleId(Uuid.parse("22222222-2222-4222-8222-222222222222"))

    private fun event(
        seq: Int,
        type: ReadingEventType,
        dwell: Long,
        scroll: Double = 0.0
    ) = ReadingEvent(userId, articleId, "session-1", seq, type, now, dwell, scroll)

    @Test
    fun `满足时长滚动心跳时为 HIGH`() {
        val policy = ReadingCompletionPolicy()
        val contentLength = 400 // 预估 60s，0.6 阈值 36s
        val events = listOf(
            event(0, ReadingEventType.OPEN, 0),
            event(1, ReadingEventType.HEARTBEAT, 20_000),
            event(2, ReadingEventType.HEARTBEAT, 20_000),
            event(3, ReadingEventType.SCROLL, 0, 0.9)
        )
        assertEquals(ReadingConfidence.HIGH, policy.confidence(events, contentLength))
    }

    @Test
    fun `缺少滚动或心跳时最多 MEDIUM`() {
        val policy = ReadingCompletionPolicy()
        val contentLength = 400
        val noScroll = listOf(
            event(0, ReadingEventType.OPEN, 0),
            event(1, ReadingEventType.HEARTBEAT, 40_000)
        )
        val noHeartbeat = listOf(
            event(0, ReadingEventType.OPEN, 0),
            event(1, ReadingEventType.SCROLL, 40_000, 0.95)
        )
        assertEquals(ReadingConfidence.MEDIUM, policy.confidence(noScroll, contentLength))
        assertEquals(ReadingConfidence.MEDIUM, policy.confidence(noHeartbeat, contentLength))
    }

    @Test
    fun `时长不足为 LOW`() {
        val policy = ReadingCompletionPolicy()
        val events = listOf(
            event(0, ReadingEventType.OPEN, 0),
            event(1, ReadingEventType.HEARTBEAT, 5_000),
            event(2, ReadingEventType.SCROLL, 0, 1.0)
        )
        assertEquals(ReadingConfidence.LOW, policy.confidence(events, 400))
    }

    @Test
    fun `只有 HIGH 才更新热度且重复事件幂等`() = runBlocking {
        val events = mutableListOf<ReadingEvent>()
        val eventRepo = object : ReadingEventRepository {
            override fun saveIfAbsent(event: ReadingEvent): Boolean {
                if (events.any { it.sessionId == event.sessionId && it.seq == event.seq }) return false
                events.add(event)
                return true
            }
            override fun findBySessionId(sessionId: String) = events.filter { it.sessionId == sessionId }
            override fun findByUserAndArticle(userId: UserId, articleId: ArticleId) = events
        }
        val states = mutableMapOf<ArticleId, UserArticleState>()
        val stateRepo = object : UserArticleStateRepository {
            override fun save(state: UserArticleState) = state.also { states[it.articleId] = it }
            override fun findByUserAndArticle(userId: UserId, articleId: ArticleId) = states[articleId]
            override fun findAllByUser(userId: UserId) = states.values.toList()
            override fun deleteByUserAndArticle(userId: UserId, articleId: ArticleId) { states.remove(articleId) }
        }
        val articleRepo = object : ArticleRepository {
            override fun save(article: io.github.lumklar.sortrss.common.domain.model.article.Article) = article
            override fun findById(id: ArticleId) = null
            override fun findByGuid(guid: String) = null
            override fun findAllByIds(ids: List<ArticleId>) = emptyList<io.github.lumklar.sortrss.common.domain.model.article.Article>()
            override fun delete(id: ArticleId) = Unit
            override fun findByFingerprint(fingerprint: String) = null
            override fun findAllByReceivedAtBetween(from: Instant, to: Instant) = emptyList<io.github.lumklar.sortrss.common.domain.model.article.Article>()
        }
        val interestRepo = object : UserKeywordInterestRepository {
            var updates = 0
            override fun findAllByUserId(userId: UserId) = emptyList<io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterest>()
            override fun addWeights(userId: UserId, increments: Map<String, Int>) { updates += increments.size }
        }
        val useCase = RecordReadingEventUseCase(
            readingEventRepository = eventRepo,
            stateRepository = stateRepo,
            articleRepository = articleRepo,
            articleKeywordRepository = object : io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository {
                override fun replaceForArticle(articleId: ArticleId, keywords: List<io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword>) = Unit
                override fun findAllByArticleIds(ids: List<ArticleId>) = emptyList<io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword>()
            },
            interestRepository = interestRepo,
            completionPolicy = ReadingCompletionPolicy()
        )

        val high = useCase(event(1, ReadingEventType.HEARTBEAT, 40_000, 0.9))
        assertTrue(high.accepted)
        assertEquals("HIGH", high.confidence)

        val duplicate = useCase(event(1, ReadingEventType.HEARTBEAT, 40_000, 0.9))
        assertFalse(duplicate.accepted)
        assertEquals(0, interestRepo.updates) // 无 article 时不更新热度
    }
}
