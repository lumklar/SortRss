package io.github.lumklar.sortrss.common.domain.model.article

import io.github.lumklar.sortrss.common.domain.model.user.UserId
import kotlin.time.Instant

/**
 * 用户与文章之间的关联对象，记录阅读状态、星标与阅读反馈。
 *
 * 阶段 4 扩展：openedAt（首次打开）、dwellMs（累计停留）、scrollDepth（最大滚动比例）、
 * readCompleted（是否判定读完）。热度只在 HIGH 置信读完时更新（D16）。
 */
data class UserArticleState(
    val userId: UserId,
    val articleId: ArticleId,
    val read: Boolean? = false,
    val starred: Boolean = false,
    val openedAt: Instant? = null,
    val dwellMs: Long = 0,
    val scrollDepth: Double = 0.0,
    val readCompleted: Boolean = false
) {
    /** 标记为已读 */
    fun markRead(): UserArticleState = copy(read = true)

    /** 标记为未读 */
    fun markUnread(): UserArticleState = copy(read = false)

    /** 标记回null */
    fun clearRead(): UserArticleState = copy(read = null)

    /** 切换星标状态 */
    fun toggleStar(): UserArticleState = copy(starred = !starred)

    /** 服务端 OPEN 埋点：详情接口被调用即记录，不依赖客户端 JS。 */
    fun markOpened(at: Instant): UserArticleState = copy(
        openedAt = openedAt ?: at,
        read = true
    )

    /** 合并客户端尽力上报的停留 / 滚动信号，取最大值避免乱序回退。 */
    fun mergeSignals(dwellDelta: Long, scroll: Double, completed: Boolean): UserArticleState = copy(
        dwellMs = (dwellMs + dwellDelta.coerceAtLeast(0)),
        scrollDepth = maxOf(scrollDepth, scroll.coerceIn(0.0, 1.0)),
        readCompleted = readCompleted || completed
    )
}
