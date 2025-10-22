package chepd.domain.pt.isel.chepd.domain

data class Turn(
    val round: Round,
    val player: User,
    val turnNumber: Int,
)
