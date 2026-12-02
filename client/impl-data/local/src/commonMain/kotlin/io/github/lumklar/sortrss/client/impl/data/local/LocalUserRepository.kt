package io.github.lumklar.sortrss.client.impl.data.local

import io.github.lumklar.sortrss.client.contract.data.model.User
import io.github.lumklar.sortrss.client.contract.data.repository.BaseRepository
import io.github.lumklar.sortrss.client.contract.data.repository.UserRepository

/**
 * 本地风味的用户仓库。
 *
 * 当前为内存态占位实现：只保证 local 风味启动不崩，数据不跨进程保留。
 * 真实本地存储（OPML 数据源 + 持久化用户）见 docs/TODO.md 阶段 1/3。
 */
class LocalUserRepository : BaseRepository<User?>(null), UserRepository {

    override val user = state

    override suspend fun fetchFromSource(): User? {
        return User.fromPersistence(
            id = 1L,
            username = "本地用户",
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
