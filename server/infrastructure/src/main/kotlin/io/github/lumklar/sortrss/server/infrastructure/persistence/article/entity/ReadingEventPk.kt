package io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity

import java.io.Serializable

/** 阅读事件幂等键 (sessionId, seq)。 */
data class ReadingEventPk(
    var sessionId: String? = null,
    var seq: Int = 0
) : Serializable {
    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
