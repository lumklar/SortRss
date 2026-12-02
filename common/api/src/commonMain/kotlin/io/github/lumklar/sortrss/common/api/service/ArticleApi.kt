package io.github.lumklar.sortrss.common.api.service

import io.github.lumklar.sortrss.common.api.annotation.ApiRoute
import io.github.lumklar.sortrss.common.api.annotation.HttpMethod
import io.github.lumklar.sortrss.common.api.dto.ApiResult
import io.github.lumklar.sortrss.common.api.dto.article.ArticleDetailDto
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventRequest
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventResultDto
import io.github.lumklar.sortrss.common.api.route.ArticleRoute

/** 文章详情与阅读反馈相关 API（阶段 4）。身份本期通过 X-Access-Key 定位用户。 */
interface ArticleApi {
    /** 文章详情：返回原文；调用即记录 OPEN 埋点（服务端可靠）。 */
    @ApiRoute(ArticleRoute.ARTICLE_DETAIL, HttpMethod.GET)
    suspend fun getArticleDetail(articleId: String, accessKey: String): ApiResult<ArticleDetailDto>

    /** 阅读事件上报：心跳 / 滚动 / 关闭，幂等键 (sessionId, seq)。 */
    @ApiRoute(ArticleRoute.READING_EVENT, HttpMethod.POST)
    suspend fun reportReadingEvent(
        articleId: String,
        accessKey: String,
        request: ReadingEventRequest
    ): ApiResult<ReadingEventResultDto>

    /** 收藏 / 取消收藏（切换），返回切换后的状态。 */
    @ApiRoute(ArticleRoute.ARTICLE_STAR, HttpMethod.POST)
    suspend fun toggleStar(articleId: String, accessKey: String): ApiResult<Boolean>
}
