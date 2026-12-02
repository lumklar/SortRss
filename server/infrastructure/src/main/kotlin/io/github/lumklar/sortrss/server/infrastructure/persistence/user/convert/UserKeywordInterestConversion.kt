package io.github.lumklar.sortrss.server.infrastructure.persistence.user.convert

import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterest
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity.UserKeywordInterestPO
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

fun UserKeywordInterest.toPO(): UserKeywordInterestPO = UserKeywordInterestPO(
    userId = userId.value.toJavaUuid(),
    keyword = keyword,
    weight = weight
)

fun UserKeywordInterestPO.toDomain(): UserKeywordInterest = UserKeywordInterest(
    userId = UserId(requireNotNull(userId).toKotlinUuid()),
    keyword = requireNotNull(keyword),
    weight = weight
)
