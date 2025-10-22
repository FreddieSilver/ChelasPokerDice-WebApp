package pt.isel.chepd.repository

import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.domain.User


interface TurnRepository {
    fun createTurn(
        round: Round,
        player: User,
        turnNumber: Int,
    ): Turn

    fun findByRound(
        round: Round,
        turnNumber: Int,
    ): Turn?

    fun findAllByRound(round: Round): List<Turn>?

    fun updateTurn(turn: Turn): Turn

}
