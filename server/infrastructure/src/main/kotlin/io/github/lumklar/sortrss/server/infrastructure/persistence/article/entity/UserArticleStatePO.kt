package io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;

@Entity
@Table(
    name = "user_article_state",
    uniqueConstraints = [UniqueConstraint(columnNames = ["user_id", "article_id"])]
)
class UserArticleStatePO(
    @EmbeddedId
    var id: UserArticleStateId? = null,

    @Column(name = "read", nullable = true)
    var read: Boolean? = false,

    @Column(name = "starred", nullable = false)
    var starred: Boolean? = false,

    @Column(name = "opened_at", nullable = true)
    var openedAt: Instant? = null,

    @Column(name = "dwell_ms", nullable = false)
    var dwellMs: Long = 0,

    @Column(name = "scroll_depth", nullable = false)
    var scrollDepth: Double = 0.0,

    @Column(name = "read_completed", nullable = false)
    var readCompleted: Boolean = false,

    @CreationTimestamp
    @Column(name = "gmt_create", nullable = false, updatable = false)
    var gmtCreate: Instant? = null,

    @UpdateTimestamp
    @Column(name = "gmt_modify", nullable = false)
    var gmtModify: Instant? = null
)
