package io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ArticleKeywordPo
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

fun ArticleKeyword.toPO(): ArticleKeywordPo = ArticleKeywordPo(
    articleId = articleId.value.toJavaUuid(),
    keyword = keyword,
    weight = weight,
    extractorVersion = extractorVersion
)

fun ArticleKeywordPo.toDomain(): ArticleKeyword = ArticleKeyword(
    articleId = ArticleId(requireNotNull(articleId).toKotlinUuid()),
    keyword = requireNotNull(keyword),
    weight = weight,
    extractorVersion = extractorVersion
)
