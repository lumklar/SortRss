package io.github.lumklar.sortrss.server.application.service.impl

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntryImpl
import com.rometools.rome.feed.synd.SyndFeedImpl
import com.rometools.rome.io.SyndFeedOutput
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO
import io.github.lumklar.sortrss.server.application.service.DigestRssRenderer
import org.springframework.stereotype.Component
import java.io.StringWriter
import java.util.Date
import kotlin.time.Instant

/**
 * ROME 渲染 RSS 2.0。
 *
 * 注意：entry 内容用 SyndContentImpl(type="text/html")，让 ROME 以 CDATA 原样输出 HTML；
 * 若直接 setDescription(String) 会被当纯文本转义，HTML 标签会显示为实体。
 */
@Component
class RomeDigestRssRenderer : DigestRssRenderer {
    override fun render(digest: DigestDTO): String {
        val feed = SyndFeedImpl().apply {
            feedType = "rss_2.0"
            title = "SortRss Digest - ${digest.dataSourceId}"
            description = "按关键词热度与时间衰减排序的聚合信息（策略 ${digest.strategyName}@${digest.strategyVersion}）"
            link = digest.entries.firstOrNull()?.link ?: ""
            publishedDate = digest.createdAt.toDate()
            entries = digest.entries.map { entry ->
                val content = SyndContentImpl().apply {
                    type = "text/html"
                    value = buildString {
                        append("<h3>").append(escapeHtml(entry.title)).append("</h3>")
                        append("<p>").append(entry.reasons.joinToString("；").let { escapeHtml(it) }).append("</p>")
                        append("<p><a href=\"").append(escapeHtml(entry.link)).append("\">阅读原文</a></p>")
                    }
                }
                SyndEntryImpl().apply {
                    title = entry.title
                    link = entry.link
                    publishedDate = entry.publishedAt.toDate()
                    description = content
                }
            }
        }
        return StringWriter().use { writer ->
            SyndFeedOutput().output(feed, writer)
            writer.toString()
        }
    }

    /** Kotlin time Instant → java.util.Date（application 模块不依赖 infrastructure 的转换工具）。 */
    private fun Instant.toDate(): Date =
        Date.from(java.time.Instant.ofEpochSecond(epochSeconds, nanosecondsOfSecond.toLong()))

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
