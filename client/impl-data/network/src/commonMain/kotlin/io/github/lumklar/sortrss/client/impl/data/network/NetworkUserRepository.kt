package io.github.lumklar.sortrss.client.impl.data.network

import io.github.lumklar.sortrss.client.contract.data.model.User
import io.github.lumklar.sortrss.client.contract.data.repository.BaseRepository
import io.github.lumklar.sortrss.client.contract.data.repository.UserRepository

/**
 * 网络风味的用户仓库。
 *
 * 当前为内存态占位实现：只保证 network 风味启动不崩，未真正调用服务端。
 * 接入 UserApi 需要补齐「当前用户」接口、统一 ID 类型与 @Serializable 契约，
 * 见 docs/TODO.md 阶段 1。
 */
class NetworkUserRepository : BaseRepository<User?>(null), UserRepository {

    override val user = state

    override suspend fun fetchFromSource(): User? {
        return User.fromPersistence(
            id = 1L,
            username = "网络用户",
            passwordHash = ""
        )
    }

    override suspend fun refreshUser() {
        refresh()
    }

    override suspend fun updateUsername(newUsername: String) {
        val updated = state.value?.let {
            User.fromPersistence(it.id, newUsername, it.passwordHash)
        } ?: User.fromPersistence(id = 1L, username = newUsername, passwordHash = "")
        updateState(updated)
    }
}
