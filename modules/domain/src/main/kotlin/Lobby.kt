package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Lobby (
    val id: Int,
    val expectedUsers: Int,
    val owner: User,
    val rounds: Int,
    val timePerRound: Int,
    val name: Name,
    val description: Description,
){
    init {
        require(expectedUsers > 2 && expectedUsers <= 6){"Number of users must be between 2 and 6"}
        require(rounds >= 1){"Number of rounds must be at least 1"}
        require(rounds < 60){"Number of rounds must be less than 60"}
        require(timePerRound in 30..180){"Time per round must be between 30 and 180 seconds"}
    }
}
