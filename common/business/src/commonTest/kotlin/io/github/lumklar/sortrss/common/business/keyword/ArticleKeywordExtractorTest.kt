package io.github.lumklar.sortrss.common.business.keyword

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArticleKeywordExtractorTest {
    private val extractor = DefaultArticleKeywordExtractor()

    @Test
    fun `latin words counted by KMP`() {
        val result = extractor.extract("kotlin coroutine", null, "kotlin flow and kotlin coroutine channel")
        val kotlin = result.firstOrNull { it.word == "kotlin" }
        assertEquals(6, kotlin?.weight, "全文 3 次 + 标题命中 bonus 3 = 6")
    }

    @Test
    fun `cjk bigram fallback`() {
        val result = extractor.extract("人工智能", null, "人工智能与机器学习，人工智能应用")
        assertTrue(result.any { it.word == "人工" })
        assertTrue(result.any { it.word == "工智" })
    }

    @Test
    fun `html tags stripped`() {
        val result = extractor.extract("标题", null, "<div>hello <b>world</b></div>")
        assertTrue(result.none { it.word.contains("div") || it.word.contains("b") })
    }
}
