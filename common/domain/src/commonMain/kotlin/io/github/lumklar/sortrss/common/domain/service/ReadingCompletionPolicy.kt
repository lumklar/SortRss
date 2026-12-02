package io.github.lumklar.sortrss.common.domain.service

import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventType

/** 读完置信度：只有 HIGH 才更新关键词热度（D16），避免埋点失效误加热度。 */
enum class ReadingConfidence { LOW, MEDIUM, HIGH }

/**
 * 读完判定规则（纯领域逻辑，无 IO）：
 * - 预估时长 = max(字数 / 400 字每分钟, 20s)
 * - 心跳间隔 15s，会话超时 30min
 * - HIGH = dwell ≥ 预估×0.6 且 scroll ≥ 0.85 且至少 1 次心跳
 * - MEDIUM = dwell ≥ 预估×0.6（缺滚动或心跳）
 * - LOW = 其余
 */
class ReadingCompletionPolicy {
    fun confidence(events: List<ReadingEvent>, contentLength: Int): ReadingConfidence {
        val dwellMs = events.sumOf { it.dwellDeltaMs.coerceAtLeast(0) }
        val maxScroll = events.maxOfOrNull { it.scrollDepth } ?: 0.0
        val heartbeats = events.count { it.type == ReadingEventType.HEARTBEAT }
        val estimatedMs = estimatedDurationMs(contentLength)

        val enoughTime = dwellMs >= estimatedMs * 0.6
        val enoughScroll = maxScroll >= 0.85
        val hasHeartbeat = heartbeats >= 1

        return when {
            enoughTime && enoughScroll && hasHeartbeat -> ReadingConfidence.HIGH
            enoughTime -> ReadingConfidence.MEDIUM
            else -> ReadingConfidence.LOW
        }
    }

    fun estimatedDurationMs(contentLength: Int): Long {
        val minutes = contentLength / 400.0
        val seconds = maxOf(minutes * 60.0, 20.0)
        return (seconds * 1000).toLong()
    }

    companion object {
        const val HEARTBEAT_INTERVAL_MS = 15_000L
        const val SESSION_TIMEOUT_MS = 30L * 60 * 1000
    }
}
