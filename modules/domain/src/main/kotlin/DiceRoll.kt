package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class DiceRoll(
    val id: UUID,
    val turn: Turn,
    val rollNumber: Int,
    val faces: List<DiceFace>,
) {
    init {
        require(faces.isNotEmpty()) { "faces must not be empty" }
    }
}
