import chepd.domain.Match
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Round(
    val id: UUID,
    val match: Match,
    val roundNumber: Int
)