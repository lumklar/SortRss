package io.github.lumklar.sortrss.server.infrastructure.persistence.digest.repository

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.digest.Digest
import io.github.lumklar.sortrss.common.domain.model.digest.DigestId
import io.github.lumklar.sortrss.common.domain.model.digest.DigestRepository
import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.convert.toDomain
import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.convert.toPO
import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.repository.jpa.DigestJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import kotlin.uuid.toJavaUuid

@Component
class DigestRepositoryImpl(
    private val jpaRepo: DigestJpaRepository
) : DigestRepository {

    @Transactional
    override fun save(digest: Digest): Digest = jpaRepo.save(digest.toPO()).toDomain()

    override fun findById(id: DigestId): Digest? =
        jpaRepo.findById(id.value.toJavaUuid()).orElse(null)?.toDomain()

    override fun findLatestByDataSourceId(dataSourceId: DataSourceId): Digest? =
        jpaRepo.findFirstByDataSourceIdOrderByCreatedAtDesc(dataSourceId.value.toJavaUuid())?.toDomain()
}
