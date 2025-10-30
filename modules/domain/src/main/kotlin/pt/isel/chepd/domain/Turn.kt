package pt.isel.chepd.domain

data class Turn(
    val id: Int,
    val round: Round,
    val player: User,
    val turnNumber: Int,
)
