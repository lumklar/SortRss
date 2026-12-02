package io.github.lumklar.sortrss.common.domain.model.article

import io.github.lumklar.sortrss.common.domain.model.user.UserId
import kotlin.time.Instant

/**
 * 阅读埋点事件。
 *
 * 幂等键 (sessionId, seq)：客户端离线队列重放同一事件不会重复累计。
 * OPEN 由服务端在详情接口调用时直接落，不依赖 JS；HEARTBEAT / SCROLL / CLOSE / TIMEOUT
 * 由客户端尽力上报，失效时不会误加热度（只有 HIGH 才更新，D16）。
 */
data class ReadingEvent(
    val userId: UserId,
    val articleId: ArticleId,
    val sessionId: String,
    val seq: Int,
    val type: ReadingEventType,
    val occurredAt: Instant,
    /** 本次心跳间隔或滚动前累计的停留增量（毫秒）。 */
    val dwellDeltaMs: Long = 0,
    /** 最大滚动比例 0.0~1.0，仅 SCROLL / CLOSE 事件携带。 */
    val scrollDepth: Double = 0.0
)

enum class ReadingEventType {
    /** 打开详情（服务端可靠记录） */
    OPEN,
    /** 阅读心跳（15s 间隔） */
    HEARTBEAT,
    /** 滚动进度 */
    SCROLL,
    /** 主动关闭页面 */
    CLOSE,
    /** 超时兜底关闭会话（30min 无心跳） */
    TIMEOUT
}
