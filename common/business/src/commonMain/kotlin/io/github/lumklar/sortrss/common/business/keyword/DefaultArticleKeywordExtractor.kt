package io.github.lumklar.sortrss.common.business.keyword

import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ExtractedKeyword

/**
 * 默认关键词抽取（D9）：简单切词 + 纯 KMP 计数。
 *
 * 切词规则：
 * - ASCII 字母数字连续串 → 一个词（小写化，长度 >= 2）
 * - CJK 连续串 → 2-gram 兜底（无词典分词，简单稳定）
 * - 其余字符视为分隔符
 *
 * 每个候选词用 KMP 在归一化文本上统计出现次数作为权重，取 topN。
 * 无第三方分词依赖，跨端一致。
 */
class DefaultArticleKeywordExtractor(
    private val topN: Int = 20,
    private val minLatinLength: Int = 2
) : ArticleKeywordExtractor {

    override val version: String = "kmp-2gram-v1"

    override fun extract(title: String, summary: String?, content: String?): List<ExtractedKeyword> {
        val raw = stripTags(listOf(title, summary, content).filterNotNull().joinToString(" "))
            .lowercase()
        if (raw.isBlank()) return emptyList()

        val candidates = tokenize(raw)
        if (candidates.isEmpty()) return emptyList()

        // KMP 计数；标题命中额外加权，让标题词排序更靠前
        val titleWords = tokenize(stripTags(title).lowercase())
        return candidates
            .map { word ->
                var weight = kmpCount(raw, word)
                if (word in titleWords) weight += TITLE_BONUS
                ExtractedKeyword(word, weight)
            }
            .filter { it.weight > 0 }
            .sortedWith(compareByDescending<ExtractedKeyword> { it.weight }.thenBy { it.word })
            .take(topN)
    }

    /** 切词：字母数字串 + CJK 2-gram。 */
    private fun tokenize(text: String): Set<String> {
        val result = linkedSetOf<String>()
        val buffer = StringBuilder()

        fun flushBuffer() {
            if (buffer.isEmpty()) return
            val word = buffer.toString()
            if (word.length >= minLatinLength && word.any { it.isDigit() || it in 'a'..'z' }) {
                result += word
            }
            buffer.setLength(0)
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c in 'a'..'z' || c.isDigit() -> buffer.append(c)
                isCjk(c) -> {
                    flushBuffer()
                    // CJK 连续串生成 2-gram
                    val end = i
                    var j = i + 1
                    while (j < text.length && isCjk(text[j])) j++
                    for (k in end until j - 1) {
                        result += text.substring(k, k + 2)
                    }
                    // 单字 CJK 也保留（短标题场景）
                    if (j - end == 1) result += text.substring(end, j)
                    i = j - 1
                }
                else -> flushBuffer()
            }
            i++
        }
        flushBuffer()
        return result
    }

    /** KMP 统计 pattern 在 text 中的非重叠出现次数。 */
    private fun kmpCount(text: String, pattern: String): Int {
        if (pattern.isEmpty() || pattern.length > text.length) return 0
        val lps = IntArray(pattern.length)
        var len = 0
        var i = 1
        while (i < pattern.length) {
            if (pattern[i] == pattern[len]) {
                len++
                lps[i] = len
                i++
            } else if (len > 0) {
                len = lps[len - 1]
            } else {
                lps[i] = 0
                i++
            }
        }

        var count = 0
        var j = 0
        var idx = 0
        while (idx < text.length) {
            if (text[idx] == pattern[j]) {
                j++
                idx++
                if (j == pattern.length) {
                    count++
                    j = 0 // 非重叠
                }
            } else if (j > 0) {
                j = lps[j - 1]
            } else {
                idx++
            }
        }
        return count
    }

    private fun stripTags(html: String): String =
        html.replace(Regex("<[^>]*>"), " ")
            .replace(Regex("&nbsp;"), " ")
            .replace(Regex("&amp;"), "&")

    private fun isCjk(c: Char): Boolean =
        c in '\u4e00'..'\u9fff' || c in '\u3400'..'\u4dbf'

    private companion object {
        const val TITLE_BONUS = 3
    }
}
