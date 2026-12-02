package io.github.lumklar.sortrss.common.api.dto.article

/** 文章详情视图：原文 + 文末链接 + 收藏状态；AI 摘要后置为独立存储（D10）。 */
data class ArticleDetailDto(
    val id: String,
    val title: String,
    val author: String?,
    val summary: String?,
    val content: String?,
    val link: String,
    val starred: Boolean,
    val readCompleted: Boolean
)

/** 阅读事件上报请求；sessionId 由客户端生成，seq 从 0 递增保证幂等。 */
data class ReadingEventRequest(
    // var + 默认值：生成无参构造与 setter，服务端 Jackson（2/3 版本并存）无需 kotlin module 即可绑定
    var sessionId: String = "",
    var seq: Int = 0,
    var type: String = "",
    var dwellDeltaMs: Long = 0,
    var scrollDepth: Double = 0.0
)

data class ReadingEventResultDto(
    val accepted: Boolean,
    val confidence: String,
    val heatIncrements: Map<String, Int>
)
