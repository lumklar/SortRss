package io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.util.UUID

/** 文章关键词：业务主键 (articleId, keyword)。 */
@Entity
@Table(name = "article_keyword")
@IdClass(ArticleKeywordPk::class)
class ArticleKeywordPo(
    @Id
    @Column(name = "article_id", nullable = false)
    var articleId: UUID? = null,

    @Id
    @Column(name = "keyword", nullable = false, length = 128)
    var keyword: String? = null,

    @Column(name = "weight", nullable = false)
    var weight: Int = 0,

    @Column(name = "extractor_version", nullable = false, length = 32)
    var extractorVersion: String = ""
)
