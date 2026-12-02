package io.github.lumklar.sortrss.common.foundation.shared.ability.id

import io.github.lumklar.sortrss.common.domain.model.feed.FeedId
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.foundation.validation.password.UUIDGenerator

class FeedIdGenerator : IdGenerator<FeedId> {
    override fun next(): FeedId = FeedId(UUIDGenerator.generateUuid())
}
