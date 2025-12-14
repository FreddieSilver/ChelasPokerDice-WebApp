package pt.isel.chepd.domain

import java.time.Instant

data class Lobby(
    val id: Int,
    val expectedUsers: Int,
    val owner: User,
    val players: List<User>,
    val rounds: Int,
    val anteValue: Int,
    val name: Name,
    val description: Description,
    var createdAt: Instant,
)
