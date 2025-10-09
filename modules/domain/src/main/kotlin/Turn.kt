package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Turn (
    val round: Round,
    val player: User,
    val turnNumber: Int
)