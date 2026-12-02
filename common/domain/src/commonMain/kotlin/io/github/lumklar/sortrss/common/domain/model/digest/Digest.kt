package io.github.lumklar.sortrss.common.domain.model.digest

import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * 聚合 Digest 聚合根（阶段 3 核心模型）。
 *
 * 粒度：每个数据源一份（D4），显式冗余 userId 用于取个人关键词热度（D18）。
 * 时间窗按文章入库时间 receivedAt 计算（D2）；排序策略以名称+版本快照记录，
 * 保证历史 Digest 可复现、可解释。
 */
class Digest private constructor(
    val id: DigestId,
    val dataSourceId: DataSourceId,
    val userId: UserId,
    val windowStart: Instant,
    val windowEnd: Instant,
    val strategyName: String,
    val strategyVersion: String,
    status: DigestStatus,
    entries: List<DigestEntry>,
    val createdAt: Instant = Clock.System.now()
) {
    var status: DigestStatus = status
        private set

    private var _entries: List<DigestEntry> = entries
    val entries: List<DigestEntry>
        get() = _entries.toList()

    companion object {
        fun create(
            id: DigestId,
            dataSourceId: DataSourceId,
            userId: UserId,
            windowStart: Instant,
            windowEnd: Instant,
            strategyName: String,
            strategyVersion: String,
            entries: List<DigestEntry>,
            createdAt: Instant = Clock.System.now()
        ): Digest {
            require(windowStart <= windowEnd) { "Digest window start must not be after end" }
            require(strategyName.isNotBlank()) { "Strategy name must not be blank" }
            require(strategyVersion.isNotBlank()) { "Strategy version must not be blank" }
            return Digest(
                id = id,
                dataSourceId = dataSourceId,
                userId = userId,
                windowStart = windowStart,
                windowEnd = windowEnd,
                strategyName = strategyName.trim(),
                strategyVersion = strategyVersion.trim(),
                status = DigestStatus.READY,
                entries = entries,
                createdAt = createdAt
            )
        }

        /** 从持久化重建（无校验，假设数据已合法）。 */
        fun reconstruct(
            id: DigestId,
            dataSourceId: DataSourceId,
            userId: UserId,
            windowStart: Instant,
            windowEnd: Instant,
            strategyName: String,
            strategyVersion: String,
            status: DigestStatus,
            entries: List<DigestEntry>,
            createdAt: Instant
        ): Digest = Digest(
            id = id,
            dataSourceId = dataSourceId,
            userId = userId,
            windowStart = windowStart,
            windowEnd = windowEnd,
            strategyName = strategyName,
            strategyVersion = strategyVersion,
            status = status,
            entries = entries,
            createdAt = createdAt
        )
    }

    fun replaceEntries(newEntries: List<DigestEntry>) {
        check(status == DigestStatus.READY) { "Only READY digest can replace entries" }
        _entries = newEntries
    }

    fun markFailed() {
        this.status = DigestStatus.FAILED
    }
}
