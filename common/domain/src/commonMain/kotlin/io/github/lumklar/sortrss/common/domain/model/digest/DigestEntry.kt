package io.github.lumklar.sortrss.common.domain.model.digest

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import kotlin.time.Instant

/**
 * Digest 内的一条聚合条目。
 *
 * - titleSnapshot 是生成时的标题快照，避免原文标题后续变更导致历史 Digest 漂移（D1）；
 * - score / reasons 来自当次选中的排序策略，reasons 用于对外解释"为什么排在这里"；
 * - 去重在入库阶段已由指纹完成（D11），这里不再引入独立去重策略。
 */
data class DigestEntry(
    val articleId: ArticleId,
    val titleSnapshot: String,
    val linkSnapshot: String,
    val publishedAt: Instant,
    val score: Double,
    val reasons: List<String>
)
