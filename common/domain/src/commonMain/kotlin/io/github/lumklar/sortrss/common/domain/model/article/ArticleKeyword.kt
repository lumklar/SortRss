package io.github.lumklar.sortrss.common.domain.model.article

/**
 * 文章关键词：入库时由 ArticleKeywordExtractor 抽取一次并持久化。
 * 业务主键为 (articleId, keyword)；weight 为出现次数，extractorVersion 便于后续重算。
 */
data class ArticleKeyword(
    val articleId: ArticleId,
    val keyword: String,
    val weight: Int,
    val extractorVersion: String
)
