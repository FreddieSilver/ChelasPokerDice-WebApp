package chepd.domain.pt.isel.chepd.domain

data class PlayerStats(
    val player: User,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val roundsPlayed: Int,
    val roundsWon: Int,
    val totalEarnings: Int,
)
