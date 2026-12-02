package io.github.lumklar.sortrss.client.impl.data.local

import io.github.lumklar.sortrss.client.contract.data.DataContractFactory
import io.github.lumklar.sortrss.client.contract.data.repository.UserRepository

class LocalDataContractFactory : DataContractFactory {
    private val userRepo = LocalUserRepository()

    override fun hello(): String {
        return "local-impl"
    }

    override fun userRepository(): UserRepository = userRepo
}