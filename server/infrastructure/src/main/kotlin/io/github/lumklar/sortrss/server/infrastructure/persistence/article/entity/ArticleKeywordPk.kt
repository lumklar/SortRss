package io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity

import java.io.Serializable
import java.util.UUID

/** ArticleKeyword 复合主键（JPA @IdClass 要求可序列化 + equals/hashCode）。 */
data class ArticleKeywordPk(
    var articleId: UUID? = null,
    var keyword: String? = null
) : Serializable {
    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
