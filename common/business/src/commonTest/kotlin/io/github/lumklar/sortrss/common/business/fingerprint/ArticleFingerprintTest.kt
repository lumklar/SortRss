package io.github.lumklar.sortrss.common.business.fingerprint

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ArticleFingerprintTest {
    private val strategy = DefaultArticleFingerprintStrategy()

    @Test
    fun `same link with tracking params produces same fingerprint`() {
        val a = strategy.fingerprint("标题", "https://example.com/a?utm_source=x&id=1", null)
        val b = strategy.fingerprint("不同标题", "http://example.com/a?utm_source=y#frag", "<p>其他正文</p>")
        assertEquals(a, b, "query/fragment/协议/标题差异都不应改变指纹")
    }

    @Test
    fun `different links produce different fingerprints`() {
        val a = strategy.fingerprint("标题", "https://example.com/a", null)
        val b = strategy.fingerprint("标题", "https://example.com/b", null)
        assertNotEquals(a, b)
    }

    @Test
    fun `missing link falls back to title and content`() {
        val a = strategy.fingerprint("标题", null, "<p>正文内容 123</p>")
        val b = strategy.fingerprint("标题", null, "<p>正文内容 123</p>")
        assertEquals(a, b)
        assertEquals(16, a.length, "FNV-1a 64bit 输出 16 位十六进制")
    }
}
