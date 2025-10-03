package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class User (
    val id: UUID,
    val name: Name,
    val password: Password
)