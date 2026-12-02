package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.common.api.dto.article.ArticleDetailDto
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventRequest
import io.github.lumklar.sortrss.common.business.reading.ReadingEventResult

/** 文章详情与阅读反馈应用服务：边界只暴露基础类型与 DTO，领域 id 转换在 impl 内部完成。 */
interface ArticleApplicationService {
    /** 文章详情 + OPEN 埋点；accessKey 定位本期用户身份。 */
    suspend fun getDetail(articleId: String, accessKey: String): ArticleDetailDto?

    suspend fun reportEvent(
        articleId: String,
        accessKey: String,
        request: ReadingEventRequest
    ): ReadingEventResult

    suspend fun toggleStar(articleId: String, accessKey: String): Boolean
}
