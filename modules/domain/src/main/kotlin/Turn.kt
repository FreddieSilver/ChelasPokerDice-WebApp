import chepd.domain.User
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Turn (
    val id: UUID,
    val round: Round,
    val player: User,
    val turnNumber: Int
)