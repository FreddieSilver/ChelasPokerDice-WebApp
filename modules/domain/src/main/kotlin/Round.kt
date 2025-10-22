package chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class Round(
    val id: Int,
    val match: Match,
    val roundNumber: Int,
    val currentTurn: Int,
    val totalAnte: Int,
    val winner: List<User>,
    val roundPlayers: List<User>,
)
