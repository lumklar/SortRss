package io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository.jpa

import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ReadingEventPk
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ReadingEventPO
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ReadingEventJpaRepository : JpaRepository<ReadingEventPO, ReadingEventPk> {
    fun findAllBySessionIdOrderBySeqAsc(sessionId: String): List<ReadingEventPO>
    fun findAllByUserIdAndArticleId(userId: UUID, articleId: UUID): List<ReadingEventPO>
}
