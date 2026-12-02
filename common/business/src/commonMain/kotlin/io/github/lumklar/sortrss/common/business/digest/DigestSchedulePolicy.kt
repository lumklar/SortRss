package io.github.lumklar.sortrss.common.business.digest

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Digest 生成周期策略（D6）：按数据源配置，默认 1 小时。
 * 未来全局可配 / 用户按源覆盖时只需替换实现，用例不感知。
 */
interface DigestSchedulePolicy {
    fun intervalFor(dataSourceId: DataSourceId): Duration
}

class DefaultDigestSchedulePolicy : DigestSchedulePolicy {
    override fun intervalFor(dataSourceId: DataSourceId): Duration = 1.hours
}
