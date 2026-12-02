package io.github.lumklar.sortrss.common.domain.shared.ability.article

/** 关键词抽取结果：词 + 权重（出现次数）。 */
data class ExtractedKeyword(val word: String, val weight: Int)

/**
 * 关键词抽取策略：从标题 / 摘要 / 正文抽词并计数。
 * 入库时抽取一次并写入 ArticleKeyword，Digest 排序时批量读回，避免每用户重复计算。
 */
interface ArticleKeywordExtractor {
    val version: String
    fun extract(title: String, summary: String?, content: String?): List<ExtractedKeyword>
}
