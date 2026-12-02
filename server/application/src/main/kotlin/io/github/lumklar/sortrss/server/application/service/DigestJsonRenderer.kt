package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO

/** Digest 结构化 JSON 视图渲染器（RSS 之外的主要视图，D3）。 */
interface DigestJsonRenderer {
    fun render(digest: DigestDTO): String
}
