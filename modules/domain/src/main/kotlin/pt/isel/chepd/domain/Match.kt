package chepd.domain.pt.isel.chepd.domain

import java.time.LocalDateTime

data class Match(
    val id: Int,
    val lobby: Lobby,
    val status: Status,
    val currentRound: Int,
    val createdAt: LocalDateTime,
    val roundPlayers: List<User>,
)
