package io.github.lumklar.sortrss.server.application.service.impl

import io.github.lumklar.sortrss.common.business.digest.DigestSchedulePolicy
import io.github.lumklar.sortrss.common.business.digest.GenerateDigestResult
import io.github.lumklar.sortrss.common.business.digest.GenerateDigestUseCase
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.server.application.service.DataSourceApplicationService
import io.github.lumklar.sortrss.common.domain.model.digest.DigestRepository
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.toDTO
import io.github.lumklar.sortrss.server.application.service.DigestApplicationService
import org.springframework.stereotype.Service
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Service
class DigestApplicationServiceImpl(
    private val generateDigestUseCase: GenerateDigestUseCase,
    private val digestRepository: DigestRepository,
    private val dataSourceRepository: DataSourceRepository,
    private val dataSourceApplicationService: DataSourceApplicationService,
    private val schedulePolicy: DigestSchedulePolicy,
    private val clock: Clock = Clock.System
) : DigestApplicationService {

    override suspend fun generate(dataSourceId: String): GenerateDigestResult =
        generateDigestUseCase(DataSourceId(Uuid.parse(dataSourceId)))

    override suspend fun latest(dataSourceId: String): DigestDTO? =
        digestRepository.findLatestByDataSourceId(DataSourceId(Uuid.parse(dataSourceId)))?.let { digest ->
            DigestDTO(
                id = digest.id.value.toString(),
                dataSourceId = digest.dataSourceId.value.toString(),
                userId = digest.userId.value.toString(),
                windowStart = digest.windowStart,
                windowEnd = digest.windowEnd,
                strategyName = digest.strategyName,
                strategyVersion = digest.strategyVersion,
                status = digest.status.name,
                entries = digest.entries.map { it.toDTO() },
                createdAt = digest.createdAt
            )
        }

    override suspend fun latestByAccessKey(accessKey: String): DigestDTO? {
        val dto = dataSourceApplicationService.findByAccessKey(accessKey)
        return latest(dto.id)
    }

    override suspend fun generateAllDue(): List<GenerateDigestResult> {
        val now = clock.now()
        return dataSourceRepository.findAll().filter { ds ->
            val last = digestRepository.findLatestByDataSourceId(ds.id)
            isDue(last?.createdAt, schedulePolicy.intervalFor(ds.id), now)
        }.map { ds -> generate(ds.id.value.toString()) }
    }

    /** 没有历史 Digest 视为到期；否则按 createdAt + interval <= now 判定。 */
    private fun isDue(lastCreatedAt: Instant?, interval: kotlin.time.Duration, now: Instant): Boolean =
        lastCreatedAt == null || now - lastCreatedAt >= interval
}
