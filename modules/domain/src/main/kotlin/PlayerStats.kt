import chepd.domain.User
import kotlinx.serialization.Serializable

@Serializable
data class PlayerStats (
    val player: User,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val roundsPlayed: Int,
    val roundsWon: Int,
    val totalEarnings: Int
)