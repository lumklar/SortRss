package io.github.lumklar.sortrss.common.domain.model.article

import kotlin.time.Instant

interface ArticleRepository {
    fun save(article: Article): Article
    fun findById(id: ArticleId): Article?
    fun findByGuid(guid: String): Article?
    fun findAllByIds(ids: List<ArticleId>): List<Article>
    fun delete(id: ArticleId)

    /** 按内容指纹查重（普通索引，非唯一；命中后由应用层决定跳过或更新入库时间）。 */
    fun findByFingerprint(fingerprint: String): Article?

    /** 按入库时间窗口取文章（Digest 生成用，D2）。 */
    fun findAllByReceivedAtBetween(from: Instant, to: Instant): List<Article>
}
