package io.github.lumklar.sortrss.server.application.service.impl

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO
import io.github.lumklar.sortrss.server.application.service.DigestJsonRenderer
import org.springframework.stereotype.Component

@Component
class JacksonDigestJsonRenderer : DigestJsonRenderer {
    private val mapper = ObjectMapper().registerKotlinModule()

    override fun render(digest: DigestDTO): String = mapper.writeValueAsString(digest)
}
