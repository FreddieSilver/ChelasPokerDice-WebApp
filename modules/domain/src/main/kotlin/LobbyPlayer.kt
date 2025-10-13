package chepd.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDateTime

@Serializable
data class LobbyPlayer(
    val lobby: Lobby,
    val user: User,
    val joinedAt: Instant,
    val isOwner: Boolean = false,
)
