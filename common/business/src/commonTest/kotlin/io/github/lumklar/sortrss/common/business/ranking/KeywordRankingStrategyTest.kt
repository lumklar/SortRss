package io.github.lumklar.sortrss.common.business.ranking

import io.github.lumklar.sortrss.common.domain.model.article.Article
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.shared.ability.article.RankingContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class KeywordRankingStrategyTest {
    private val now = Instant.fromEpochSeconds(10_000)

    private fun article(n: Int, receivedAt: Instant = now): Article = Article.create(
        id = ArticleId(Uuid.parse("11111111-1111-4111-8111-${n.toString().padStart(12, '0')}")),
        title = "文章 $n",
        link = "https://example.com/$n",
        publishedAt = now,
        receivedAt = receivedAt
    )

    @Test
    fun `用户热度命中的文章排在没有热度的前面`() {
        val a = article(1)
        val b = article(2)
        val strategy = KeywordRankingStrategy()
        val result = strategy.rank(
            RankingContext(
                articles = listOf(a, b),
                keywordsByArticle = mapOf(
                    a.id to listOf(ArticleKeyword(a.id, "kotlin", 3, "1.0")),
                    b.id to listOf(ArticleKeyword(b.id, "rust", 3, "1.0"))
                ),
                userInterests = mapOf("kotlin" to 5),
                windowStart = Instant.fromEpochSeconds(0),
                windowEnd = now
            )
        )

        assertEquals(a.id, result.first().article.id)
        assertTrue(result.first().score > result.last().score)
        assertTrue(result.first().reasons.any { it.contains("kotlin") && it.contains("热度 5") })
    }

    @Test
    fun `相同输入排序稳定`() {
        val a = article(1)
        val b = article(2)
        val context = RankingContext(
            articles = listOf(b, a),
            keywordsByArticle = mapOf(
                a.id to listOf(ArticleKeyword(a.id, "same", 2, "1.0")),
                b.id to listOf(ArticleKeyword(b.id, "same", 2, "1.0"))
            ),
            userInterests = emptyMap(),
            windowStart = Instant.fromEpochSeconds(0),
            windowEnd = now
        )
        val strategy = KeywordRankingStrategy()

        val first = strategy.rank(context).map { it.article.id }
        val second = strategy.rank(context).map { it.article.id }

        assertEquals(first, second)
        assertEquals(first, first.sortedBy { it.value.toString() })
    }

    @Test
    fun `越接近窗口末端分越高`() {
        val fresh = article(1, receivedAt = now - 60.seconds)
        val stale = article(2, receivedAt = now - 86_400.seconds)
        val strategy = KeywordRankingStrategy()
        val result = strategy.rank(
            RankingContext(
                articles = listOf(stale, fresh),
                keywordsByArticle = mapOf(
                    fresh.id to listOf(ArticleKeyword(fresh.id, "news", 2, "1.0")),
                    stale.id to listOf(ArticleKeyword(stale.id, "news", 2, "1.0"))
                ),
                userInterests = emptyMap(),
                windowStart = now - 172_800.seconds,
                windowEnd = now
            )
        )

        assertEquals(fresh.id, result.first().article.id)
        assertTrue(result.first().reasons.any { it.contains("时间系数") })
    }
}
