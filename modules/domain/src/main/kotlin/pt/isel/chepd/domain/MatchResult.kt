package chepd.domain.pt.isel.chepd.domain

import java.util.*


data class MatchResult(
    val id: UUID,
    val match: Match,
    val player: User,
    val position: Int,
    val earnings: Int,
)
