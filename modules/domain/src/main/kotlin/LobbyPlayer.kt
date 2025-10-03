import chepd.domain.Lobby
import chepd.domain.User
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class LobbyPlayer (
    val lobby: Lobby,
    val user: User,
    val joinedAt: LocalDateTime,
    val isOwner: Boolean = false
){
}