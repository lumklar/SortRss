package io.github.lumklar.sortrss.server.infrastructure.persistence.digest.convert

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceId
import io.github.lumklar.sortrss.common.domain.model.digest.Digest
import io.github.lumklar.sortrss.common.domain.model.digest.DigestEntry
import io.github.lumklar.sortrss.common.domain.model.digest.DigestId
import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.entity.DigestEntryPO
import io.github.lumklar.sortrss.server.infrastructure.persistence.digest.entity.DigestPO
import io.github.lumklar.sortrss.server.infrastructure.util.toJavaInstant
import io.github.lumklar.sortrss.server.infrastructure.util.toKotlinInstant
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

private val reasonsMapper = ObjectMapper()

/** entry 主键用 digestId+position 派生，保证同一 Digest 重建不产生新 id（幂等）。 */
private fun entryUuid(digestUuid: java.util.UUID, position: Int): java.util.UUID =
    java.util.UUID.nameUUIDFromBytes("$digestUuid:$position".toByteArray())

fun Digest.toPO(): DigestPO {
    val digestUuid = id.value.toJavaUuid()
    val po = DigestPO(
        id = digestUuid,
        dataSourceId = dataSourceId.value.toJavaUuid(),
        userId = userId.value.toJavaUuid(),
        windowStart = windowStart.toJavaInstant(),
        windowEnd = windowEnd.toJavaInstant(),
        strategyName = strategyName,
        strategyVersion = strategyVersion,
        status = status,
        createdAt = createdAt.toJavaInstant()
    )
    po.entries = entries.mapIndexed { index, entry ->
        DigestEntryPO(
            id = entryUuid(digestUuid, index),
            digest = po,
            position = index,
            articleId = entry.articleId.value.toJavaUuid(),
            titleSnapshot = entry.titleSnapshot,
            linkSnapshot = entry.linkSnapshot,
            publishedAt = entry.publishedAt.toJavaInstant(),
            score = entry.score,
            reasonsJson = reasonsMapper.writeValueAsString(entry.reasons)
        )
    }.toMutableList()
    return po
}

fun DigestPO.toDomain(): Digest {
    val id = requireNotNull(id) { "DigestPO.id must not be null" }
    val entries = entries.sortedBy { it.position }.map { entry ->
        DigestEntry(
            articleId = ArticleId(requireNotNull(entry.articleId).toKotlinUuid()),
            titleSnapshot = requireNotNull(entry.titleSnapshot),
            linkSnapshot = requireNotNull(entry.linkSnapshot),
            publishedAt = requireNotNull(entry.publishedAt).toKotlinInstant(),
            score = entry.score,
            reasons = reasonsMapper.readValue(entry.reasonsJson, object : TypeReference<List<String>>() {})
        )
    }
    return Digest.reconstruct(
        id = DigestId(id.toKotlinUuid()),
        dataSourceId = DataSourceId(requireNotNull(dataSourceId).toKotlinUuid()),
        userId = UserId(requireNotNull(userId).toKotlinUuid()),
        windowStart = requireNotNull(windowStart).toKotlinInstant(),
        windowEnd = requireNotNull(windowEnd).toKotlinInstant(),
        strategyName = requireNotNull(strategyName),
        strategyVersion = requireNotNull(strategyVersion),
        status = status,
        entries = entries,
        createdAt = requireNotNull(createdAt).toKotlinInstant()
    )
}
