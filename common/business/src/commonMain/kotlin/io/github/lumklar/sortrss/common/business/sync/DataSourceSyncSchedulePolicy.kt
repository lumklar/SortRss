package io.github.lumklar.sortrss.common.business.sync

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * 数据源拉取周期策略：按数据源配置。
 * 默认 15min；后续改为全局可配 / 用户按源覆盖时，只需替换实现，不动调用方。
 */
interface DataSourceSyncSchedulePolicy {
    fun intervalFor(dataSourceId: DataSourceId): Duration
}

class DefaultDataSourceSyncSchedulePolicy : DataSourceSyncSchedulePolicy {
    override fun intervalFor(dataSourceId: DataSourceId): Duration = 15.minutes
}
