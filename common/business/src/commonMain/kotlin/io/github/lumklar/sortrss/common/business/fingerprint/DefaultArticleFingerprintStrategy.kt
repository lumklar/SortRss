package io.github.lumklar.sortrss.common.business.fingerprint

import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleFingerprintStrategy

/**
 * 默认指纹策略（D8）：规范化 link → 去 query / 追踪参数、小写、压空白；
 * 无 link 时用 title + 正文前 N 字。FNV-1a 64bit，纯 Kotlin 手写，跨端一致。
 *
 * 不要求唯一索引（D8 修订）：幂等靠应用层 findByFingerprint 先查后写 + 单源同步串行。
 */
class DefaultArticleFingerprintStrategy(
    private val contentFallbackChars: Int = 256
) : ArticleFingerprintStrategy {

    override fun fingerprint(title: String, link: String?, content: String?): String {
        val normalized = normalizeLink(link)?.takeIf { it.isNotBlank() }
            ?: normalizeFallback(title, content, contentFallbackChars)
        return fnv1a64(normalized).toHexString()
    }

    /** 去协议 / query / fragment / 追踪参数，小写，压空白。 */
    private fun normalizeLink(link: String?): String? {
        if (link.isNullOrBlank()) return null
        var s = link.trim().lowercase()
        val fragment = s.indexOf('#')
        if (fragment >= 0) s = s.substring(0, fragment)
        val query = s.indexOf('?')
        if (query >= 0) s = s.substring(0, query)
        s = s.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        // 压制连续空白（URL 里罕见，但规范化统一处理）
        return s.replace(Regex("\\s+"), "").trimEnd('/')
    }

    private fun normalizeFallback(title: String, content: String?, limit: Int): String {
        val body = content?.let { stripTags(it) }?.take(limit).orEmpty()
        return "${title.trim().lowercase()}|$body".replace(Regex("\\s+"), " ")
    }

    /** 正文可能含 HTML，去标签后再参与指纹，避免标签差异导致指纹漂移。 */
    private fun stripTags(html: String): String =
        html.replace(Regex("<[^>]*>"), " ")
            .replace(Regex("&nbsp;"), " ")
            .replace(Regex("&amp;"), "&")

    companion object {
        private const val OFFSET_BASIS = 0xcbf29ce484222325UL
        private const val PRIME = 0x100000001b3UL

        /** FNV-1a 64bit：逐字节 XOR 后乘质数。 */
        fun fnv1a64(input: String): ULong {
            var hash = OFFSET_BASIS
            for (byte in input.encodeToByteArray()) {
                hash = (hash xor byte.toULong()) * PRIME
            }
            return hash
        }

        private fun ULong.toHexString(): String = this.toString(16).padStart(16, '0')
    }
}
