package chepd.domain

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class User (
    val id: Int,
    val name: Name,
    val email: Email,
    val password: PasswordValidationInfo,
    val balance: Int = 100,
    val createdAt: LocalDateTime
)