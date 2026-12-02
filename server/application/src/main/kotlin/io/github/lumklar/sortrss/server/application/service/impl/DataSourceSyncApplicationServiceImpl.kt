package io.github.lumklar.sortrss.server.application.service.impl

import io.github.lumklar.sortrss.common.business.sync.DataSourceSyncSchedulePolicy
import io.github.lumklar.sortrss.common.business.sync.SyncDataSourceResult
import io.github.lumklar.sortrss.common.business.sync.SyncDataSourceUseCase
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.shared.enums.DataSourceType
import io.github.lumklar.sortrss.server.application.service.DataSourceSyncApplicationService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * 同步应用服务：单源串行（按 dataSourceId 加 Mutex），失败不吞异常交给调度器记录。
 * 到期判断用 lastSyncTime + policy.intervalFor(id)，仅同步到期的 Fever 源。
 */
/**
 * 注意：类与 override 方法必须显式 open。ExceptionAspect 的切点匹配 service 包下接口方法，
 * 本类虽在 impl 子包但接口位于 service 包，会被 CGLIB 代理；又因通过 @Bean 装配、未打 @Service，
 * kotlin-spring 插件不会自动 open，final 类会导致启动期 AopConfigException。
 */
open class DataSourceSyncApplicationServiceImpl(
    private val useCase: SyncDataSourceUseCase,
    private val dataSourceRepository: DataSourceRepository,
    private val schedulePolicy: DataSourceSyncSchedulePolicy,
    private val clock: Clock = Clock.System
) : DataSourceSyncApplicationService {

    private val locks = mutableMapOf<DataSourceId, Mutex>()

    open override suspend fun sync(dataSourceId: DataSourceId): SyncDataSourceResult {
        val mutex = synchronized(locks) { locks.getOrPut(dataSourceId) { Mutex() } }
        return mutex.withLock { useCase(dataSourceId) }
    }

    open override suspend fun syncAllDue(): List<SyncDataSourceResult> {
        val now = clock.now()
        val due = dataSourceRepository.findAll().filter { ds ->
            ds.type == DataSourceType.FEVER_API &&
                ds.lastSyncTime?.let { now - it >= schedulePolicy.intervalFor(ds.id) } ?: true
        }
        return due.map { sync(it.id) }
    }
}
