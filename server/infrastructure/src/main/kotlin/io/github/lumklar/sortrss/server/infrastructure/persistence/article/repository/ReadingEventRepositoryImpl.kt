package io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository

import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert.toDomain
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert.toPO
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ReadingEventPk
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository.jpa.ReadingEventJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import kotlin.uuid.toJavaUuid

@Component
class ReadingEventRepositoryImpl(
    private val jpaRepo: ReadingEventJpaRepository
) : ReadingEventRepository {

    @Transactional
    override fun saveIfAbsent(event: ReadingEvent): Boolean {
        val pk = ReadingEventPk(event.sessionId, event.seq)
        if (jpaRepo.existsById(pk)) return false
        jpaRepo.save(event.toPO())
        return true
    }

    override fun findBySessionId(sessionId: String): List<ReadingEvent> =
        jpaRepo.findAllBySessionIdOrderBySeqAsc(sessionId).map { it.toDomain() }

    override fun findByUserAndArticle(userId: UserId, articleId: io.github.lumklar.sortrss.common.domain.model.article.ArticleId): List<ReadingEvent> =
        jpaRepo.findAllByUserIdAndArticleId(
            userId.value.toJavaUuid(),
            articleId.value.toJavaUuid()
        ).map { it.toDomain() }
}
