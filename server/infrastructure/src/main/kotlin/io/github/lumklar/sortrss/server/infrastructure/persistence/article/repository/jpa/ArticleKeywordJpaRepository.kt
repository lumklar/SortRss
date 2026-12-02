package io.github.lumklar.sortrss.server.infrastructure.persistence.article.repository.jpa

import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ArticleKeywordPo
import io.github.lumklar.sortrss.server.infrastructure.persistence.article.entity.ArticleKeywordPk
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ArticleKeywordJpaRepository : JpaRepository<ArticleKeywordPo, ArticleKeywordPk> {
    fun findAllByArticleIdIn(ids: List<UUID>): List<ArticleKeywordPo>

    @Modifying
    @Query("delete from ArticleKeywordPo k where k.articleId = :articleId")
    fun deleteByArticleId(@Param("articleId") articleId: UUID)
}
