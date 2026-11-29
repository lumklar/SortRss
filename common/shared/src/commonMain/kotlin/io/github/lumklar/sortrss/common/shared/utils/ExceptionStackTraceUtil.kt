package io.github.lumklar.sortrss.common.shared.utils

/**
 * 异常堆栈格式化工具（纯 Kotlin Common，使用标准库 API）
 */
object ExceptionStackTraceUtil {

    /** 根因链最多展开层数：防御 cause 指向自身或互相引用造成的死循环 */
    private const val MAX_CAUSE_DEPTH = 5

    /**
     * 返回 List<String>，包含异常类型、消息、根因链和堆栈跟踪行（最多 maxFrames 行）。
     * 使用 [Throwable.stackTraceToString] 获取原生堆栈字符串，再按行拆分。
     * 不进行包过滤，因为 Common 中无法解析堆栈元素。
     */
    fun formatStackTrace(throwable: Throwable?, maxFrames: Int = 15): List<String> {
        if (throwable == null) {
            return listOf("无异常堆栈")
        }

        val lines = mutableListOf<String>()
        lines.add("【异常类型】: ${throwable::class.simpleName}")
        lines.add("【异常信息】: ${throwable.message ?: "无消息"}")

        // 显式展开 cause 链：JVM 的 stackTraceToString 自带 "Caused by"，
        // JS/Wasm 上却不含 cause，只有自己遍历才能拿到根因。
        var cause = throwable.cause
        var depth = 1
        while (cause != null && depth <= MAX_CAUSE_DEPTH) {
            lines.add("【根因异常】: ${cause::class.simpleName}: ${cause.message ?: "无消息"}")
            cause = cause.cause
            depth++
        }

        lines.add("【堆栈跟踪】:")

        // 获取完整堆栈字符串，按换行分割，过滤空行，取前 maxFrames 行
        val fullStack = throwable.stackTraceToString()
        val stackLines = fullStack
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(maxFrames)

        lines.addAll(stackLines)

        return lines
    }
}