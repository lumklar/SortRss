package io.github.lumklar.sortrss.server.adaptor.web

import io.github.lumklar.sortrss.common.api.dto.feed.FeverFeedRequest
import io.github.lumklar.sortrss.server.application.pojo.datasource.command.GetOrCreateDataSourceCommand
import io.github.lumklar.sortrss.server.application.pojo.datasource.dto.DataSourceDTO
import io.github.lumklar.sortrss.server.application.pojo.datasource.dto.DataSourceTypeDto
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO
import io.github.lumklar.sortrss.server.application.service.DataSourceApplicationService
import io.github.lumklar.sortrss.server.application.service.DigestApplicationService
import io.github.lumklar.sortrss.server.application.service.DigestJsonRenderer
import io.github.lumklar.sortrss.server.application.service.DigestRssRenderer
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.time.Instant

class FeedControllerHeaderTest {

    private class StubDataSourceService : DataSourceApplicationService {
        var lastCommand: GetOrCreateDataSourceCommand? = null
        var keyToReturn = "issued-access-key"
        var idToReturn = "datasource-id-1"

        override suspend fun getOrCreateDataSource(command: GetOrCreateDataSourceCommand): DataSourceDTO {
            lastCommand = command
            return DataSourceDTO(
                id = idToReturn,
                userId = "user-id-1",
                type = DataSourceTypeDto.FEVER_API,
                accessKey = keyToReturn
            )
        }

        override suspend fun findByAccessKey(accessKey: String): DataSourceDTO {
            if (accessKey != keyToReturn) throw AssertionError("unexpected key: $accessKey")
            return DataSourceDTO(id = idToReturn, userId = "user-id-1", type = DataSourceTypeDto.FEVER_API)
        }
    }

    private class StubDigestService : DigestApplicationService {
        var latestDigest: DigestDTO? = null
        var lastKey: String? = null

        override suspend fun generate(dataSourceId: String) =
            throw UnsupportedOperationException()

        override suspend fun latest(dataSourceId: String) =
            latestDigest

        override suspend fun latestByAccessKey(accessKey: String): DigestDTO? {
            lastKey = accessKey
            return latestDigest
        }

        override suspend fun generateAllDue() = emptyList<io.github.lumklar.sortrss.common.business.digest.GenerateDigestResult>()
    }

    private fun controller(
        ds: StubDataSourceService = StubDataSourceService(),
        digest: StubDigestService = StubDigestService(),
        response: MockHttpServletResponse = MockHttpServletResponse()
    ): FeedController = FeedController(
        ds,
        digest,
        object : DigestRssRenderer { override fun render(d: DigestDTO) = "<rss/>" },
        object : DigestJsonRenderer { override fun render(d: DigestDTO) = "{}" },
        response
    )

    @Test
    fun `fever feed writes access key and datasource id only to response headers`() = runBlocking {
        val response = MockHttpServletResponse()
        val controller = controller(response = response)

        val body = controller.feverFeed(
            FeverFeedRequest(
                endpoint = "http://example.com/fever",
                username = "user",
                password = "pass"
            )
        )

        assertEquals("issued-access-key", response.getHeader("X-Access-Key"))
        assertEquals("datasource-id-1", response.getHeader("X-Data-Source-Id"))
        assertTrue(body.contains("创建成功"), "body 保持现有文本契约")
        assertTrue(!body.contains("issued-access-key"), "凭证不进 body")
    }

    @Test
    fun `feed by key uses rss view by default`() = runBlocking {
        val response = MockHttpServletResponse()
        val digest = StubDigestService().apply {
            latestDigest = DigestDTO(
                id = "digest-1",
                dataSourceId = "datasource-id-1",
                userId = "user-id-1",
                windowStart = Instant.fromEpochSeconds(0),
                windowEnd = Instant.fromEpochSeconds(3600),
                strategyName = "keyword",
                strategyVersion = "1.0",
                status = "READY",
                entries = emptyList(),
                createdAt = Instant.fromEpochSeconds(3600)
            )
        }
        val controller = controller(digest = digest, response = response)

        val body = controller.feedByKey("issued-access-key", null)

        assertEquals("issued-access-key", digest.lastKey)
        assertEquals("<rss/>", body)
        assertEquals("application/rss+xml;charset=UTF-8", response.getHeader("Content-Type"))
    }

    @Test
    fun `feed by key supports json view`() = runBlocking {
        val response = MockHttpServletResponse()
        val digest = StubDigestService().apply {
            latestDigest = DigestDTO(
                id = "digest-1",
                dataSourceId = "datasource-id-1",
                userId = "user-id-1",
                windowStart = Instant.fromEpochSeconds(0),
                windowEnd = Instant.fromEpochSeconds(3600),
                strategyName = "keyword",
                strategyVersion = "1.0",
                status = "READY",
                entries = emptyList(),
                createdAt = Instant.fromEpochSeconds(3600)
            )
        }
        val controller = controller(digest = digest, response = response)

        val body = controller.feedByKey("issued-access-key", "json")

        assertEquals("{}", body)
        assertEquals("application/json;charset=UTF-8", response.getHeader("Content-Type"))
    }
}
