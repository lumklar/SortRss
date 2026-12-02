package io.github.lumklar.sortrss.server.infrastructure.persistence.user.repository

import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterest
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.convert.toDomain
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.convert.toPO
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.repository.jpa.UserKeywordInterestJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import kotlin.uuid.toJavaUuid

@Component
class UserKeywordInterestRepositoryImpl(
    private val jpaRepo: UserKeywordInterestJpaRepository
) : UserKeywordInterestRepository {

    override fun findAllByUserId(userId: UserId): List<UserKeywordInterest> =
        jpaRepo.findAllByUserId(userId.value.toJavaUuid()).map { it.toDomain() }

    @Transactional
    override fun addWeights(userId: UserId, increments: Map<String, Int>) {
        val userUuid = userId.value.toJavaUuid()
        increments.forEach { (keyword, delta) ->
            if (keyword.isBlank() || delta == 0) return@forEach
            val existing = jpaRepo.findByUserIdAndKeyword(userUuid, keyword)
            if (existing == null) {
                jpaRepo.save(
                    UserKeywordInterest(userId = userId, keyword = keyword, weight = delta).toPO()
                )
            } else {
                existing.weight += delta
                jpaRepo.save(existing)
            }
        }
    }
}
