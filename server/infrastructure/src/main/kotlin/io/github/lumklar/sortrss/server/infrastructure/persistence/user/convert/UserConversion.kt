package io.github.lumklar.sortrss.server.infrastructure.persistence.user.convert

import io.github.lumklar.sortrss.common.domain.model.user.RegistrationSource
import io.github.lumklar.sortrss.common.domain.model.user.User
import io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity.UserPO
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

/**
 * UserPO → User 领域模型
 */
fun UserPO.toDomain(): User {
    // 所有必需字段必须存在，否则视为数据损坏
    val id = requireNotNull(this.id) { "UserPO.id must not be null" }
    val username = requireNotNull(this.username) { "UserPO.username must not be null" }
    val source = requireNotNull(this.registrationSource) { "UserPO.registrationSource must not be null" }

    require(username.isNotBlank()) { "Username cannot be blank" }
    // 匿名 / 外部来源用户本来就没有密码；只有本地注册用户必须有密码哈希
    if (source == RegistrationSource.LOCAL) {
        require(!this.password.isNullOrBlank()) { "Password hash cannot be blank for LOCAL user" }
    }

    val uuid = id.toKotlinUuid()
    return User.reconstruct(
        id = uuid,
        username = username,
        passwordHash = this.password,
        registrationSource = source
    )
}

/**
 * User 领域模型 → UserPO
 */
fun User.toPO(): UserPO {
    return UserPO(
        id = this.id.value.toJavaUuid(),
        username = this.username.value,
        password = this.getPasswordHash(),
        registrationSource = this.registrationSource,
        gmtCreate = null,
        gmtModify = null
    )
}