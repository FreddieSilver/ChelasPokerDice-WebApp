package chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: Int,
    val name: Name,
    val email: Email,
    val passwordValidationInfo: PasswordValidationInfo,
    val balance: Int = 100,
)
