package chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class Turn(
    val round: Round,
    val player: User,
    val turnNumber: Int,
)
