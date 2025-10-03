import chepd.domain.Match
import chepd.domain.User
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class MatchResult (
    val id: UUID,
    val match: Match,
    val player: User,
    val position: Int,
    val earnings: Int
)