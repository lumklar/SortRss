package io.github.lumklar.sortrss.server.infrastructure.persistence.digest.repository.jpa

import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.entity.DigestPO
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DigestJpaRepository : JpaRepository<DigestPO, UUID> {
    fun findFirstByDataSourceIdOrderByCreatedAtDesc(dataSourceId: UUID): DigestPO?
}
