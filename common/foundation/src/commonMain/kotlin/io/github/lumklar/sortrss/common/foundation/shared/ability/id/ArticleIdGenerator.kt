package io.github.lumklar.sortrss.common.foundation.shared.ability.id

import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.foundation.validation.password.UUIDGenerator

class ArticleIdGenerator : IdGenerator<ArticleId> {
    override fun next(): ArticleId = ArticleId(UUIDGenerator.generateUuid())
}
