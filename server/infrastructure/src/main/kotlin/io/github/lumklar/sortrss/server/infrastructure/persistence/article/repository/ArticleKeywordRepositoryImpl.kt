package io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeyword
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert.toDomain
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.convert.toPO
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository.jpa.ArticleKeywordJpaRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import kotlin.uuid.toJavaUuid

@Component
class ArticleKeywordRepositoryImpl(
    private val jpaRepo: ArticleKeywordJpaRepository
) : ArticleKeywordRepository {

    @Transactional
    override fun replaceForArticle(articleId: ArticleId, keywords: List<ArticleKeyword>) {
        val uuid = articleId.value.toJavaUuid()
        jpaRepo.deleteByArticleId(uuid)
        jpaRepo.flush()
        keywords.forEach { jpaRepo.save(it.toPO()) }
    }

    override fun findAllByArticleIds(ids: List<ArticleId>): List<ArticleKeyword> {
        if (ids.isEmpty()) return emptyList()
        return jpaRepo.findAllByArticleIdIn(ids.map { it.value.toJavaUuid() })
            .map { it.toDomain() }
    }
}
