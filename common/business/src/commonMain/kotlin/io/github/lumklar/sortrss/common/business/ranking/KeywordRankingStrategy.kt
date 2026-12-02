package io.github.lumklar.sortrss.common.business.ranking

import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleRankingStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.RankedArticle
import io.github.lumklar.sortrss.common.domain.shared.ability.article.RankingContext
import kotlin.math.ln
import kotlin.time.Instant

/**
 * 关键词 + 时间衰减排序（本期默认策略）。
 *
 * score = keywordScore × timeFactor + hotBonus
 *  - keywordScore = Σ (词权重 × 用户热度)，用户无热度时词权重本身仍贡献基础分；
 *  - timeFactor = 1 / (1 + ln(1 + 距窗口结束的小时数))，越接近窗口结束分越高；
 *  - hotBonus = 有任一关键词命中用户热度时 +0.5，保证"用户感兴趣"优先。
 *
 * 排序确定性：主键 score 降序，同分按 publishedAt 降序、再按 article.id 字典序，
 * 保证相同输入顺序稳定（验收要求）。
 */
class KeywordRankingStrategy : ArticleRankingStrategy {
    override val name: String = "keyword"
    override val version: String = "1.0"

    override fun rank(context: RankingContext): List<RankedArticle> {
        val ranked = context.articles.map { article ->
            val keywords: List<ArticleKeyword> = context.keywordsByArticle[article.id].orEmpty()
            var keywordScore = 0.0
            var matchedInterests = 0
            val reasonParts = mutableListOf<String>()

            keywords.forEach { kw ->
                val heat = context.userInterests[kw.keyword] ?: 0
                val weight = kw.weight.toDouble()
                keywordScore += weight * (1.0 + heat.toDouble())
                if (heat > 0) {
                    matchedInterests++
                    if (reasonParts.size < 3) {
                        reasonParts += "关键词「${kw.keyword}」热度 $heat"
                    }
                }
            }

            val ageHours = hoursBetween(article.receivedAt, context.windowEnd)
            val timeFactor = 1.0 / (1.0 + ln(1.0 + ageHours.coerceAtLeast(0.0)))
            val hotBonus = if (matchedInterests > 0) 0.5 else 0.0
            val score = keywordScore * timeFactor + hotBonus

            if (reasonParts.isEmpty() && keywords.isNotEmpty()) {
                reasonParts += "关键词「${keywords.maxByOrNull { it.weight }?.keyword.orEmpty()}」出现 ${keywords.maxOf { it.weight }} 次"
            }
            // KMP commonMain 没有 String.format（JVM-only），手工保留 1 / 2 位小数
            val ageText = (ageHours * 10).toLong() / 10.0
            val factorText = (timeFactor * 100).toLong() / 100.0
            reasonParts += "入库时间距窗口末端 ${ageText}h，时间系数 $factorText"

            RankedArticle(article, score, reasonParts.take(3))
        }

        return ranked.sortedWith(
            compareByDescending<RankedArticle> { it.score }
                .thenByDescending { it.article.publishedAt }
                .thenBy { it.article.id.value.toString() }
        )
    }

    private fun hoursBetween(from: Instant, to: Instant): Double =
        (to.epochSeconds - from.epochSeconds) / 3600.0
}
