package io.github.lumklar.sortrss.common.domain.model.article

interface ArticleKeywordRepository {
    /** 覆盖式写入：先删该文章旧关键词，再批量插入。 */
    fun replaceForArticle(articleId: ArticleId, keywords: List<ArticleKeyword>)

    /** 批量查询，避免 Digest 排序时 N+1。 */
    fun findAllByArticleIds(ids: List<ArticleId>): List<ArticleKeyword>
}
