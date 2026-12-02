package io.github.lumklar.sortrss.common.foundation.shared.ability.id

import io.github.lumklar.sortrss.common.domain.model.digest.DigestId
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.foundation.validation.password.UUIDGenerator

class DigestIdGenerator : IdGenerator<DigestId> {
    override fun next(): DigestId = DigestId(UUIDGenerator.generateUuid())
}
