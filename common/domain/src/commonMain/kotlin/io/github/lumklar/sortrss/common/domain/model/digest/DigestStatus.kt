package io.github.lumklar.sortrss.common.domain.model.digest

/**
 * Digest 生命周期状态。
 */
enum class DigestStatus {
    /** 生成中，尚未对外可见 */
    GENERATING,

    /** 已生成，可对外输出 */
    READY,

    /** 生成失败（保留现场便于排查） */
    FAILED
}
