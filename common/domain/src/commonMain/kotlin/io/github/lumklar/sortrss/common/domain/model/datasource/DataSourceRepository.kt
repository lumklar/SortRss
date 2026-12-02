package io.github.lumklar.sortrss.common.domain.model.datasource

import io.github.lumklar.sortrss.common.domain.model.user.UserId

interface DataSourceRepository {
    fun save(dataSource: DataSource): DataSource
    fun findById(id: DataSourceId): DataSource?
    fun findByUserId(userId: UserId): List<DataSource>

    /** 全部数据源（定时任务扫描用）。 */
    fun findAll(): List<DataSource>
    fun findByConnectionDetails(details: DataSourceConnectionDetails): DataSource?

    /** 按系统凭证定位数据源；凭证不区分大小写匹配由底层保证。 */
    fun findByAccessKey(accessKey: String): DataSource?

    fun existsByConnectionDetails(details: DataSourceConnectionDetails): Boolean
    fun delete(dataSource: DataSource)
}