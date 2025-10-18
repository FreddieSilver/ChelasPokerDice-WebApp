package chepd.repository

import chepd.domain.DiceRoll
import chepd.domain.Round
import chepd.domain.Turn
import chepd.domain.User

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

    fun findCurrentDiceRoll(turn: Turn): DiceRoll?
}
