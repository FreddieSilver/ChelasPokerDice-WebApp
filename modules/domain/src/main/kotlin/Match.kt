package chepd.domain

import java.time.LocalDateTime
import java.util.UUID

data class Match(
    val id: Int,
    val lobby: Lobby,
    val status: Status,
    val currentRound: Int,
    val createdAt: LocalDateTime,
)