package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.server.application.pojo.datasource.command.GetOrCreateDataSourceCommand
import io.github.lumklar.sortrss.server.application.pojo.datasource.dto.DataSourceDTO

interface DataSourceApplicationService {
    suspend fun getOrCreateDataSource(command: GetOrCreateDataSourceCommand): DataSourceDTO

    /** 按系统凭证定位数据源；凭证无效或未签发时抛应用层异常。 */
    suspend fun findByAccessKey(accessKey: String): DataSourceDTO
}
