package io.github.lumklar.sortrss.server.infrastructure.persistence.user.repository.jpa

import io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity.UserKeywordInterestPk
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity.UserKeywordInterestPO
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserKeywordInterestJpaRepository : JpaRepository<UserKeywordInterestPO, UserKeywordInterestPk> {
    fun findAllByUserId(userId: UUID): List<UserKeywordInterestPO>
    fun findByUserIdAndKeyword(userId: UUID, keyword: String): UserKeywordInterestPO?
}
