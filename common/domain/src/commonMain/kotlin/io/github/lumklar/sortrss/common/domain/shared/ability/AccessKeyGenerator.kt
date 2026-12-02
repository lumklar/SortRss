package io.github.lumklar.sortrss.common.domain.shared.ability

/**
 * 系统访问凭证生成器。
 *
 * 凭证由服务端在数据源首次接入时签发，用于后续凭此获取聚合信息，
 * 与数据源自身的第三方凭证（connectionDetails）严格区分。
 * 实现方负责保证随机性与不可预测性；interface 只声明能力，便于跨端与测试替换。
 */
interface AccessKeyGenerator {
    fun next(): String
}
