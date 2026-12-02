package io.github.lumklar.sortrss.server.application.service

import io.github.lumklar.sortrss.server.application.pojo.digest.dto.DigestDTO

/** Digest → RSS XML 视图渲染器（RSS 只是 Digest 的一种视图，D3）。 */
interface DigestRssRenderer {
    fun render(digest: DigestDTO): String
}
