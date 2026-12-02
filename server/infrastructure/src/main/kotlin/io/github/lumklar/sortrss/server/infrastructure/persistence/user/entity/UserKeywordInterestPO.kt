package io.github.lumklar.sortrss.server.infrastructure.persistence.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "user_keyword_interest")
@IdClass(UserKeywordInterestPk::class)
class UserKeywordInterestPO(
    @Id
    @Column(name = "user_id", nullable = false)
    var userId: UUID? = null,

    @Id
    @Column(name = "keyword", nullable = false, length = 128)
    var keyword: String? = null,

    @Column(name = "weight", nullable = false)
    var weight: Int = 0
)
