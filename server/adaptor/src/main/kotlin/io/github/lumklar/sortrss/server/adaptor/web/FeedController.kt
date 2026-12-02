package io.github.lumklar.sortrss.server.adaptor.web

import io.github.lumklar.sortrss.common.api.dto.feed.FeverFeedRequest
import io.github.lumklar.sortrss.common.api.dto.feed.GoogleFeedRequest
import io.github.lumklar.sortrss.common.api.service.FeedApi
import io.github.lumklar.sortrss.server.application.pojo.datasource.command.DataSourceConnectionCommand
import io.github.lumklar.sortrss.server.application.pojo.datasource.command.GetOrCreateDataSourceCommand
import io.github.lumklar.sortrss.server.application.service.DataSourceApplicationService
import io.github.lumklar.sortrss.server.application.service.DigestApplicationService
import io.github.lumklar.sortrss.server.application.service.DigestJsonRenderer
import io.github.lumklar.sortrss.server.application.service.DigestRssRenderer
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes

val logger = KotlinLogging.logger { }

private const val HEADER_ACCESS_KEY = "X-Access-Key"
private const val HEADER_DATA_SOURCE_ID = "X-Data-Source-Id"

/**
 * 路由统一由 [io.github.lumklar.sortrss.common.api.annotation.ApiRoute] 声明，
 * 实现方法上不再重复写 @GetMapping，避免两处配置漂移。
 */
@RestController
class FeedController(
    private val dataSourceApplicationService: DataSourceApplicationService,
    private val digestApplicationService: DigestApplicationService,
    private val rssRenderer: DigestRssRenderer,
    private val jsonRenderer: DigestJsonRenderer,
    private val response: HttpServletResponse
) : FeedApi {
    override suspend fun feverFeed(
        @ModelAttribute request: FeverFeedRequest
    ): String {
        val command = DataSourceConnectionCommand.Fever(request.endpoint, request.username, request.password)
        return buildResponse(command)
    }

    override suspend fun googleFeed(
        @ModelAttribute request: GoogleFeedRequest
    ): String {
        val command = DataSourceConnectionCommand.GoogleReader(request.endpoint, request.accessToken)
        return buildResponse(command)
    }

    /**
     * 凭系统凭证获取该数据源最近一份 Digest。
     * 凭证只走 header，不进 body / URL（D17）；RSS / JSON 均为 Digest 的视图（D3）。
     */
    override suspend fun feedByKey(
        @RequestHeader(HEADER_ACCESS_KEY) accessKey: String,
        @RequestParam(required = false) format: String?
    ): String {
        // suspend 挂起点前解引用真实 response，避免跨线程后 request-scope 代理失效
        val targetResponse = currentResponse()
        val digest = digestApplicationService.latestByAccessKey(accessKey)
            ?: return "暂无聚合信息，请稍后再试"

        return when (format?.lowercase()) {
            "json" -> {
                targetResponse.setHeader("Content-Type", "application/json;charset=UTF-8")
                jsonRenderer.render(digest)
            }
            else -> {
                targetResponse.setHeader("Content-Type", "application/rss+xml;charset=UTF-8")
                rssRenderer.render(digest)
            }
        }
    }

    private suspend fun buildResponse(command: DataSourceConnectionCommand): String {
        // getOrCreateDataSource 是 suspend，恢复时可能已换线程；构造注入的 HttpServletResponse 是
        // request-scope 代理，跨线程后 RequestContextHolder 无绑定会抛 IllegalStateException。
        // 因此在挂起点之前先解引用出真实的 response，后续写 header 用这个局部引用。
        val targetResponse = currentResponse()
        val dto = dataSourceApplicationService.getOrCreateDataSource(
            GetOrCreateDataSourceCommand(connection = command)
        )
        // 系统凭证与数据源 id 只走响应 header，body 保持现有文本，不改变契约结构（D15/D17）
        targetResponse.setHeader(HEADER_ACCESS_KEY, dto.accessKey)
        targetResponse.setHeader(HEADER_DATA_SOURCE_ID, dto.id)
        return "创建成功，id为：" + dto.id
    }

    /** 挂起点前调用：取出真实 response；单测无 web 上下文时回退到构造注入的 mock。 */
    private fun currentResponse(): HttpServletResponse =
        (RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes)
            ?.response ?: response
}
