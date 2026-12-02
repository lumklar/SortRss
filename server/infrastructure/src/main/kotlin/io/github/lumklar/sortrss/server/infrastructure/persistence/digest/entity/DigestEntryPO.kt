package io.github.lumklar.sortrss.server.infrastructure.persistence.digest.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "digest_entry",
    indexes = [Index(name = "idx_digest_entry_digest_position", columnList = "digest_id, position")]
)
class DigestEntryPO(
    @Id
    @Column(name = "id", nullable = false)
    var id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "digest_id", nullable = false)
    var digest: DigestPO? = null,

    @Column(name = "position", nullable = false)
    var position: Int = 0,

    @Column(name = "article_id", nullable = false)
    var articleId: UUID? = null,

    @Column(name = "title_snapshot", nullable = false, length = 512)
    var titleSnapshot: String? = null,

    @Column(name = "link_snapshot", nullable = false, length = 2048)
    var linkSnapshot: String? = null,

    @Column(name = "published_at", nullable = false)
    var publishedAt: Instant? = null,

    @Column(name = "score", nullable = false)
    var score: Double = 0.0,

    /** reasons 以 JSON 数组字符串存储，读回时反序列化（列表短、无需独立表）。 */
    @Column(name = "reasons_json", nullable = false, length = 2048)
    var reasonsJson: String = "[]"
)
