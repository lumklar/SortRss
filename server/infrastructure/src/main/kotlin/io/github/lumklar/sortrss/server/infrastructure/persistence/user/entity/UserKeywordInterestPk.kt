package io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity

import java.io.Serializable
import java.util.UUID

/** 用户关键词热度复合主键。 */
data class UserKeywordInterestPk(
    var userId: UUID? = null,
    var keyword: String? = null
) : Serializable {
    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
