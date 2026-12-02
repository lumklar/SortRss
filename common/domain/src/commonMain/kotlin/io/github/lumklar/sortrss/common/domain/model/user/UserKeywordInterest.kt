package io.github.lumklar.sortrss.common.domain.model.user

/**
 * 用户关键词热度：阅读反馈（阶段 4）累计，排序策略（阶段 3）读取。
 * 业务主键 (userId, keyword)，weight 为累计分值。
 */
data class UserKeywordInterest(
    val userId: UserId,
    val keyword: String,
    val weight: Int
)
