package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class User (
    val id: Int,
    val name: Name,
    val email: Email,
    val password: Password
)