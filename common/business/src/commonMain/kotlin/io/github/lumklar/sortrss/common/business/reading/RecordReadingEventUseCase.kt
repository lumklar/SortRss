package io.github.lumklar.sortrss.common.business.reading

import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventRepository
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventType
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleState
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleStateRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.common.domain.service.ReadingCompletionPolicy
import io.github.lumklar.sortrss.common.domain.service.ReadingConfidence

/** 阅读事件处理结果，便于 API 返回与观测。 */
data class ReadingEventResult(
    val accepted: Boolean,
    /** 置信度以字符串输出，避免领域 enum 泄漏到适配层（如 Api DTO）。 */
    val confidence: String,
    val heatIncrements: Map<String, Int>
)

/**
 * 记录阅读事件并更新用户反馈（阶段 4 核心用例）：
 * 1. 幂等写 ReadingEvent（sessionId+seq 重复直接返回 accepted=false）；
 * 2. OPEN 立即标记 UserArticleState.openedAt（服务端可靠，不依赖 JS）；
 * 3. 合并停留/滚动信号到 UserArticleState；
 * 4. 用同一会话全部事件做置信判定；只有 HIGH 才加热度（OPEN +1 / HIGH 额外 +3，D16）。
 */
class RecordReadingEventUseCase(
    private val readingEventRepository: ReadingEventRepository,
    private val stateRepository: UserArticleStateRepository,
    private val articleRepository: ArticleRepository,
    private val articleKeywordRepository: ArticleKeywordRepository,
    private val interestRepository: UserKeywordInterestRepository,
    private val completionPolicy: ReadingCompletionPolicy
) {
    suspend operator fun invoke(event: ReadingEvent): ReadingEventResult {
        // 1) 幂等：同一 (sessionId, seq) 重放直接拒绝，不重复累计
        if (!readingEventRepository.saveIfAbsent(event)) {
            return ReadingEventResult(false, ReadingConfidence.LOW.name, emptyMap())
        }

        // 2) 合并状态：OPEN 由服务端详情接口落，不依赖客户端 JS
        val current = stateRepository.findByUserAndArticle(event.userId, event.articleId)
            ?: UserArticleState(userId = event.userId, articleId = event.articleId)
        val updated = when (event.type) {
            ReadingEventType.OPEN -> current.markOpened(event.occurredAt)
            else -> current.mergeSignals(event.dwellDeltaMs, event.scrollDepth, false)
        }
        stateRepository.save(updated)

        // 3) 置信判定：用同一会话全部事件，避免单条事件误判
        val sessionEvents = readingEventRepository.findBySessionId(event.sessionId)
        val article = articleRepository.findById(event.articleId)
        val contentLength = article?.let { (it.content ?: "").length + it.title.length } ?: 0
        val confidence = completionPolicy.confidence(sessionEvents, contentLength)

        // 4) 只有 HIGH 更新热度（D16）；热度词直接取文章已入库关键词，无需重算
        val increments = mutableMapOf<String, Int>()
        if (confidence == ReadingConfidence.HIGH && article != null) {
            articleKeywordRepository.findAllByArticleIds(listOf(article.id))
                .forEach { kw -> increments[kw.keyword] = 4 } // OPEN +1，HIGH 读完额外 +3
            if (increments.isNotEmpty()) {
                interestRepository.addWeights(event.userId, increments)
                stateRepository.save(updated.copy(readCompleted = true))
            }
        }

        return ReadingEventResult(true, confidence.name, increments)
    }
}
