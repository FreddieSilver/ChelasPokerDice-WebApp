import chepd.domain.Lobby
import chepd.domain.User
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class Invitation (
    val lobby: Lobby,
    val createdBy: User,
    val usedBy: User? = null, // possible to be a list, so multiple users can use the same invitation
    val code: String,
    val usedAt: LocalDateTime
){

}