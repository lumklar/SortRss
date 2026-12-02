package io.github.lumklar.sortrss.common.domain.shared.ability.article

/**
 * 文章指纹策略：把一篇文章的标题 / 链接 / 正文映射为稳定的内容指纹。
 *
 * 指纹在**入库时**生成并持久化（普通索引、非唯一），用于跨批次幂等去重。
 * 不同实现可以替换（如后续 AI 语义指纹），但签名保持不变。
 */
interface ArticleFingerprintStrategy {
    fun fingerprint(title: String, link: String?, content: String?): String
}
