package io.github.lumklar.sortrss.common.domain.shared.ability.article

import io.github.lumklar.sortrss.common.domain.model.article.Article
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterest
import kotlin.time.Instant

/** 排序输入：一次 Digest 生成窗口内的全部候选文章及其关键词、用户热度。 */
data class RankingContext(
    val articles: List<Article>,
    val keywordsByArticle: Map<ArticleId, List<ArticleKeyword>>,
    val userInterests: Map<String, Int>,
    val windowStart: Instant,
    val windowEnd: Instant
)

/** 排序输出：分数 + 可解释理由（对外展示"为什么排在这里"）。 */
data class RankedArticle(
    val article: Article,
    val score: Double,
    val reasons: List<String>
)

/**
 * 文章排序策略（可插拔，D1/D5）。
 *
 * 本期默认关键词实现；未来 AI 排序实现只需新增一个 Bean，不改用例签名。
 * 策略必须确定性：相同输入产生相同顺序（验收要求）。
 */
interface ArticleRankingStrategy {
    val name: String
    val version: String
    fun rank(context: RankingContext): List<RankedArticle>
}
