package io.github.lumklar.sortrss.common.domain.model.user

interface UserKeywordInterestRepository {
    fun findAllByUserId(userId: UserId): List<UserKeywordInterest>

    /** 批量累加热度（OPEN +1 / HIGH 读完额外 +3，D16），不存在则创建。 */
    fun addWeights(userId: UserId, increments: Map<String, Int>)
}
