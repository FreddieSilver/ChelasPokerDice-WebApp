package chepd.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDateTime

@Serializable
data class Lobby(
    val id: Int,
    val expectedUsers: Int,
    val owner: User,
    val players: List<User>,
    val rounds: Int,
    val timePerRound: Int,
    val name: Name,
    val description: Description,
    var createdAt: Instant
)
