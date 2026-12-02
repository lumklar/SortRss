package io.github.lumklar.sortrss.server.adaptor.web.api

import io.github.lumklar.sortrss.common.api.dto.ApiResult
import io.github.lumklar.sortrss.common.api.dto.ApiResultCode
import io.github.lumklar.sortrss.common.api.dto.article.ArticleDetailDto
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventRequest
import io.github.lumklar.sortrss.common.api.dto.article.ReadingEventResultDto
import io.github.lumklar.sortrss.common.api.service.ArticleApi
import io.github.lumklar.sortrss.server.application.service.ArticleApplicationService
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController

/** 文章详情与阅读埋点 Controller（阶段 4）。路由由 ArticleApi 的 @ApiRoute 声明。 */
@RestController
class ArticleController(
    private val articleApplicationService: ArticleApplicationService
) : ArticleApi {

    override suspend fun getArticleDetail(
        @PathVariable articleId: String,
        @RequestHeader("X-Access-Key") accessKey: String
    ): ApiResult<ArticleDetailDto> {
        val dto = articleApplicationService.getDetail(articleId, accessKey)
            ?: return ApiResult.failure(ApiResultCode.NOT_FOUND)
        return ApiResult.success(dto)
    }

    override suspend fun reportReadingEvent(
        @PathVariable articleId: String,
        @RequestHeader("X-Access-Key") accessKey: String,
        @RequestBody request: ReadingEventRequest
    ): ApiResult<ReadingEventResultDto> {
        val result = articleApplicationService.reportEvent(articleId, accessKey, request)
        return ApiResult.success(
            ReadingEventResultDto(
                accepted = result.accepted,
                confidence = result.confidence,
                heatIncrements = result.heatIncrements
            )
        )
    }

    override suspend fun toggleStar(
        @PathVariable articleId: String,
        @RequestHeader("X-Access-Key") accessKey: String
    ): ApiResult<Boolean> = ApiResult.success(
        articleApplicationService.toggleStar(articleId, accessKey)
    )
}
