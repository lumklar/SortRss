package io.github.lumklar.sortrss.server.application.pojo.datasource.dto

data class DataSourceDTO(
    val id: String,
    val userId: String,
    val type: DataSourceTypeDto,
    /** 系统凭证：仅首次接入响应需要透出到 header，其他场景忽略。 */
    val accessKey: String = "",
)
