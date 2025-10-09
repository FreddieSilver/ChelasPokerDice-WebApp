package chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class MatchPlayer (
    val match: Match,
    val player: User,
    val finalBalance: Int,
    val isActive: Boolean = false,
)
