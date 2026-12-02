package io.github.lumklar.sortrss.common.api.route

object ArticleRoute {
    const val ARTICLE_BASE = "/api/articles"
    /** 文章详情（含 OPEN 埋点） */
    const val ARTICLE_DETAIL = "$ARTICLE_BASE/{articleId}"
    /** 阅读事件上报（幂等键 sessionId + seq） */
    const val READING_EVENT = "$ARTICLE_BASE/{articleId}/events"
    /** 收藏 / 取消收藏（切换） */
    const val ARTICLE_STAR = "$ARTICLE_BASE/{articleId}/star"
}
