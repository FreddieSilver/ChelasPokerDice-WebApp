package chepd.domain

import java.time.LocalDateTime
import java.util.UUID

data class Match(
    val id: UUID,
    val lobby: Lobby,
    val status: String, //What's the status options?
    val currentRound: Int,
    val createdAt: LocalDateTime,
)