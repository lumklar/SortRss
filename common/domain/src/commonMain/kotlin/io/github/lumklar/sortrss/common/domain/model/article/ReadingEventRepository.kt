package io.github.lumklar.sortrss.common.domain.model.article

import io.github.lumklar.sortrss.common.domain.model.user.UserId

interface ReadingEventRepository {
    /** 幂等写入：相同 (sessionId, seq) 已存在则忽略，返回 false。 */
    fun saveIfAbsent(event: ReadingEvent): Boolean

    fun findBySessionId(sessionId: String): List<ReadingEvent>

    fun findByUserAndArticle(userId: UserId, articleId: ArticleId): List<ReadingEvent>
}
