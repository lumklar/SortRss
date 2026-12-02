package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.common.business.digest.GenerateDigestResult
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO

/**
 * Digest 应用服务。
 *
 * 边界约定：入参 / 出参只用基础类型与 DTO，不把领域 value class 暴露到适配层；
 * String → DataSourceId 的转换在 impl 内部完成（D18 的冗余字段由 DTO 承载）。
 */
interface DigestApplicationService {
    /** 为指定数据源立即生成一份 Digest（调度与手动补跑共用）。 */
    suspend fun generate(dataSourceId: String): GenerateDigestResult

    /** 取数据源最近一份 Digest；无则返回 null（由 Controller 决定 404 文案）。 */
    suspend fun latest(dataSourceId: String): DigestDTO?

    /** 按系统凭证取最近一份 Digest，凭证有效性由 DataSourceApplicationService 校验。 */
    suspend fun latestByAccessKey(accessKey: String): DigestDTO?

    /** 扫描所有数据源，为到达聚合周期（默认 1h，按源配置）的源生成 Digest。 */
    suspend fun generateAllDue(): List<GenerateDigestResult>
}
