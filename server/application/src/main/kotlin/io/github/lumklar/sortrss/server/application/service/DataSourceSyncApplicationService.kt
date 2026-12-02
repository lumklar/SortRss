package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.business.sync.SyncDataSourceResult

/** 数据源同步应用服务：供定时任务 / 手动触发调用。 */
interface DataSourceSyncApplicationService {
    /** 同步单个数据源；同一数据源的并发调用由实现串行化。 */
    suspend fun sync(dataSourceId: DataSourceId): SyncDataSourceResult

    /** 同步全部到期的 Fever 数据源（按 15min 策略，可覆盖）。 */
    suspend fun syncAllDue(): List<SyncDataSourceResult>
}
