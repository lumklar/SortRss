package io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEvent
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ReadingEventPO
import io.github.lumklar.sortrss.server.infrastructure.util.toJavaInstant
import io.github.lumklar.sortrss.server.infrastructure.util.toKotlinInstant
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

fun ReadingEvent.toPO(): ReadingEventPO = ReadingEventPO(
    sessionId = sessionId,
    seq = seq,
    userId = userId.value.toJavaUuid(),
    articleId = articleId.value.toJavaUuid(),
    type = type,
    occurredAt = occurredAt.toJavaInstant(),
    dwellDeltaMs = dwellDeltaMs,
    scrollDepth = scrollDepth
)

fun ReadingEventPO.toDomain(): ReadingEvent = ReadingEvent(
    userId = UserId(requireNotNull(userId).toKotlinUuid()),
    articleId = ArticleId(requireNotNull(articleId).toKotlinUuid()),
    sessionId = requireNotNull(sessionId),
    seq = seq,
    type = type,
    occurredAt = requireNotNull(occurredAt).toKotlinInstant(),
    dwellDeltaMs = dwellDeltaMs,
    scrollDepth = scrollDepth
)
