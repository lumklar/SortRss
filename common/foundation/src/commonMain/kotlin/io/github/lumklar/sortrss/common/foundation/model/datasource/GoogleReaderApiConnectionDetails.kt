package io.github.lumklar.sortrss.common.foundation.model.datasource

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceConnectionDetails
import io.github.lumklar.sortrss.common.domain.shared.enums.DataSourceType
import io.github.lumklar.sortrss.common.domain.shared.valueobjects.Url

/**
 * Google Reader API 连接详情
 */
data class GoogleReaderApiConnectionDetails(
    val endpoint: Url,
    val accessToken: String
) : DataSourceConnectionDetails {
    override val type: DataSourceType = DataSourceType.GOOGLE_READER_API

    // TODO(G3): accessToken 参与 identityKey 会导致 token 一换就被当作新数据源走新建分支，
    // 与「凭证变更则更新原记录」冲突。Google Reader 落地时改为稳定账号标识进 identityKey，
    // token 只作为可变的凭证内容（hasSameContentAs 负责检测变更）。
    override val identityKey: String =
        "google-reader:${endpoint.value.trimEnd('/')}:$accessToken"

    init {
        require(accessToken.isNotBlank()) { "Access token cannot be blank" }
    }
}
