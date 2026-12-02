package io.github.lumklar.sortrss.server.adaptor.job

import io.github.lumklar.sortrss.server.application.service.DataSourceSyncApplicationService
import io.github.lumklar.sortrss.server.application.service.DigestApplicationService
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled

/**
 * 定时任务锚点：每 1 分钟扫描到期的 Fever 数据源并同步。
 *
 * 具体周期由 DataSourceSyncSchedulePolicy 决定（默认 15min），
 * 这里用 1min 的 tick 是为了让「按数据源配置不同周期」生效，后续改全局配置只动策略。
 */
@Configuration
@EnableScheduling
class JobAnchor(
    private val syncService: DataSourceSyncApplicationService,
    private val digestService: DigestApplicationService,
    @Value("\${sortrss.sync.enabled:true}")
    private val enabled: Boolean,
    @Value("\${sortrss.digest.enabled:true}")
    private val digestEnabled: Boolean
) {
    @Scheduled(
        fixedDelayString = "\${sortrss.sync.tick-ms:60000}",
        initialDelayString = "\${sortrss.sync.initial-delay-ms:10000}"
    )
    fun syncTick() {
        if (!enabled) return
        runBlocking {
            try {
                val results = syncService.syncAllDue()
                if (results.isNotEmpty()) {
                    log.info(
                        "同步完成 {} 个数据源，新建 {} 篇，指纹跳过 {} 篇，失败 {} 篇",
                        results.size,
                        results.sumOf { it.articlesCreated },
                        results.sumOf { it.articlesSkippedDuplicate },
                        results.sumOf { it.articlesFailed }
                    )
                }
            } catch (e: Exception) {
                // 记录后由下一次 tick 重试（同步用例幂等）
                log.error("数据源同步失败: {}", e.message, e)
            }
        }
    }

    /** 按数据源配置的周期生成 Digest（默认 1h），与同步 tick 独立可开关。 */
    @Scheduled(
        fixedDelayString = "\${sortrss.digest.tick-ms:60000}",
        initialDelayString = "\${sortrss.digest.initial-delay-ms:30000}"
    )
    fun digestTick() {
        if (!digestEnabled) return
        runBlocking {
            try {
                val results = digestService.generateAllDue()
                if (results.isNotEmpty()) {
                    log.info(
                        "聚合完成 {} 个数据源，共 {} 条聚合条目",
                        results.size,
                        results.sumOf { it.entryCount }
                    )
                }
            } catch (e: Exception) {
                log.error("Digest 生成失败: {}", e.message, e)
            }
        }
    }

    companion object {
        private val log = LoggerFactory.getLogger(JobAnchor::class.java)
    }
}
