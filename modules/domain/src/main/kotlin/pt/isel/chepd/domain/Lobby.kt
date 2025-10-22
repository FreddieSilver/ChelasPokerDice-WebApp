package chepd.domain.pt.isel.chepd.domain

import java.time.Instant

data class Lobby(
    val id: Int,
    val expectedUsers: Int,
    val owner: User,
    val players: List<User>,
    val rounds: Int,
    val timePerRound: Int,
    val name: Name,
    val description: Description,
    var createdAt: Instant,
)
