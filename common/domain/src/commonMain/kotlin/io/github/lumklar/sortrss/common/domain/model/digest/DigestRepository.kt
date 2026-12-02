package io.github.lumklar.sortrss.common.domain.model.digest

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId

interface DigestRepository {
    fun save(digest: Digest): Digest

    fun findById(id: DigestId): Digest?

    /** 取某数据源最近一份已生成的 Digest（RSS / current 视图用）。 */
    fun findLatestByDataSourceId(dataSourceId: DataSourceId): Digest?
}
