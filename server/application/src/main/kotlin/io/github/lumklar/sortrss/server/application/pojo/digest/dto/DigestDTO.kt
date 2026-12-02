package io.github.lumklar.sortrss.server.application.pojo.digest.dto

import io.github.lumklar.sortrss.common.domain.model.digest.DigestEntry
import kotlin.time.Instant

/** 结构化 Digest 视图（JSON 出口；RSS 只是它的另一种视图，D3）。 */
data class DigestDTO(
    val id: String,
    val dataSourceId: String,
    val userId: String,
    val windowStart: Instant,
    val windowEnd: Instant,
    val strategyName: String,
    val strategyVersion: String,
    val status: String,
    val entries: List<DigestEntryDTO>,
    val createdAt: Instant
)

data class DigestEntryDTO(
    val articleId: String,
    val title: String,
    val link: String,
    val publishedAt: Instant,
    val score: Double,
    val reasons: List<String>
)

fun DigestEntry.toDTO(): DigestEntryDTO = DigestEntryDTO(
    articleId = articleId.value.toString(),
    title = titleSnapshot,
    link = linkSnapshot,
    publishedAt = publishedAt,
    score = score,
    reasons = reasons
)
