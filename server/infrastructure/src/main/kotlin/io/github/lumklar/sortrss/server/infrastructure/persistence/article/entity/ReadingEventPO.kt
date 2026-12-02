package io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity

import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "reading_event",
    indexes = [
        Index(name = "idx_reading_event_user_article", columnList = "user_id, article_id"),
        Index(name = "idx_reading_event_session", columnList = "session_id")
    ]
)
@IdClass(ReadingEventPk::class)
class ReadingEventPO(
    @Id
    @Column(name = "session_id", nullable = false, length = 128)
    var sessionId: String? = null,

    @Id
    @Column(name = "seq", nullable = false)
    var seq: Int = 0,

    @Column(name = "user_id", nullable = false)
    var userId: UUID? = null,

    @Column(name = "article_id", nullable = false)
    var articleId: UUID? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    var type: ReadingEventType = ReadingEventType.OPEN,

    @Column(name = "occurred_at", nullable = false)
    var occurredAt: Instant? = null,

    @Column(name = "dwell_delta_ms", nullable = false)
    var dwellDeltaMs: Long = 0,

    @Column(name = "scroll_depth", nullable = false)
    var scrollDepth: Double = 0.0
)
