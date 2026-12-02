package io.github.lumklar.sortrss.server.infrastructure.security

import io.github.lumklar.sortrss.common.domain.shared.ability.AccessKeyGenerator
import java.security.SecureRandom
import java.util.Base64

/**
 * 服务端系统凭证生成器：SecureRandom 取 32 字节，base64url 无填充编码（43 字符）。
 *
 * 凭证只在首次接入时生成并持久化，不做轮换；随机源使用 JVM 的 SecureRandom，
 * 不落入 common 模块，保持领域层跨端纯净。
 */
class SecureRandomAccessKeyGenerator(
    private val secureRandom: SecureRandom = SecureRandom()
) : AccessKeyGenerator {
    override fun next(): String {
        val bytes = ByteArray(KEY_BYTES)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private companion object {
        const val KEY_BYTES = 32
    }
}
