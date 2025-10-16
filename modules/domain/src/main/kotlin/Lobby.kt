package chepd.domain

import kotlinx.serialization.Serializable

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
)
