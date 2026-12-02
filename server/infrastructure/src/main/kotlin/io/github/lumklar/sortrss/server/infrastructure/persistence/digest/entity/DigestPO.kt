package io.github.lumklar.sortrss.server.infrastructure.persistence.digest.entity

import io.github.lumklar.sortrss.common.domain.model.digest.DigestStatus
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "digest",
    indexes = [
        Index(name = "idx_digest_data_source_created", columnList = "data_source_id, created_at"),
        Index(name = "idx_digest_window", columnList = "window_start, window_end")
    ]
)
class DigestPO(
    @Id
    @Column(name = "id", nullable = false)
    var id: UUID? = null,

    @Column(name = "data_source_id", nullable = false)
    var dataSourceId: UUID? = null,

    @Column(name = "user_id", nullable = false)
    var userId: UUID? = null,

    @Column(name = "window_start", nullable = false)
    var windowStart: Instant? = null,

    @Column(name = "window_end", nullable = false)
    var windowEnd: Instant? = null,

    @Column(name = "strategy_name", nullable = false, length = 64)
    var strategyName: String? = null,

    @Column(name = "strategy_version", nullable = false, length = 32)
    var strategyVersion: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: DigestStatus = DigestStatus.READY,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant? = null,

    @OneToMany(mappedBy = "digest", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    var entries: MutableList<DigestEntryPO> = mutableListOf()
)
