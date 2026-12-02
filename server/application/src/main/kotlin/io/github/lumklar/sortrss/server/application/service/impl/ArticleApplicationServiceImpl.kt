package io.github.lumklar.sortrss.server.application.service.impl

import io.github.lumklar.sortrss.common.api.dto.article.ArticleDetailDto
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventRequest
import io.github.lumklar.sortrss.common.business.reading.ReadingEventResult
import io.github.lumklar.sortrss.common.business.reading.RecordReadingEventUseCase
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventType
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleState
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleStateRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.server.application.service.ArticleApplicationService
import io.github.lumklar.sortrss.server.application.service.DataSourceApplicationService
import org.springframework.stereotype.Service
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * 文章详情与阅读反馈应用服务。
 * 本期无登录鉴权，用户身份由 X-Access-Key → DataSourceDTO.userId 定位（D4）。
 */
@Service
class ArticleApplicationServiceImpl(
    private val articleRepository: ArticleRepository,
    private val stateRepository: UserArticleStateRepository,
    private val dataSourceApplicationService: DataSourceApplicationService,
    private val recordReadingEvent: RecordReadingEventUseCase,
    private val clock: Clock = Clock.System
) : ArticleApplicationService {

    override suspend fun getDetail(articleId: String, accessKey: String): ArticleDetailDto? {
        val id = ArticleId(Uuid.parse(articleId))
        val article = articleRepository.findById(id) ?: return null
        val userId = userIdOf(accessKey)

        // OPEN 埋点：服务端直接落，不依赖客户端 JS（详情接口被调用即记录）
        recordReadingEvent(
            ReadingEvent(
                userId = userId,
                articleId = id,
                sessionId = OPEN_SESSION_PREFIX + articleId,
                seq = 0,
                type = ReadingEventType.OPEN,
                occurredAt = clock.now()
            )
        )

        val state = stateRepository.findByUserAndArticle(userId, id)
        return ArticleDetailDto(
            id = article.id.value.toString(),
            title = article.title,
            author = article.author,
            summary = article.summary,
            content = article.content,
            link = article.link,
            starred = state?.starred ?: false,
            readCompleted = state?.readCompleted ?: false
        )
    }

    override suspend fun reportEvent(
        articleId: String,
        accessKey: String,
        request: ReadingEventRequest
    ): ReadingEventResult {
        val type = runCatching { ReadingEventType.valueOf(request.type.uppercase()) }
            .getOrElse { ReadingEventType.HEARTBEAT }
        return recordReadingEvent(
            ReadingEvent(
                userId = userIdOf(accessKey),
                articleId = ArticleId(Uuid.parse(articleId)),
                sessionId = request.sessionId,
                seq = request.seq,
                type = type,
                occurredAt = clock.now(),
                dwellDeltaMs = request.dwellDeltaMs,
                scrollDepth = request.scrollDepth
            )
        )
    }

    override suspend fun toggleStar(articleId: String, accessKey: String): Boolean {
        val userId = userIdOf(accessKey)
        val id = ArticleId(Uuid.parse(articleId))
        val current = stateRepository.findByUserAndArticle(userId, id)
            ?: UserArticleState(userId = userId, articleId = id)
        val updated = current.toggleStar()
        stateRepository.save(updated)
        return updated.starred
    }

    private suspend fun userIdOf(accessKey: String): UserId =
        UserId(Uuid.parse(dataSourceApplicationService.findByAccessKey(accessKey).userId))

    companion object {
        /** 服务端 OPEN 用固定 sessionId，保证同一篇文章的 OPEN 只记一次（幂等）。 */
        private const val OPEN_SESSION_PREFIX = "server-open:"
    }
}
