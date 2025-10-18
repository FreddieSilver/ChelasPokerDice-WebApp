package chepd.repositoryMem

import chepd.domain.DiceRoll
import chepd.domain.Lobby
import chepd.domain.Match
import chepd.domain.Round
import chepd.domain.Turn
import chepd.domain.User
import chepd.repository.RoundRepository
import chepd.repository.TurnRepository

class RepositoryTurnInMem(
) : TurnRepository {
    private val turns = mutableListOf<Turn>()

    override fun createTurn(
        round: Round,
        player: User,
        turnNumber: Int
    ): Turn {
        val turn =Turn(
            round = round,
            player = player,
            turnNumber = turnNumber
        )
        turns.add(turn)
        return turn
    }

    override fun findByRound(round: Round, turnNumber: Int): Turn? {
        return turns.firstOrNull { it.round == round && it.turnNumber == turnNumber }
    }

    override fun findAllByRound(round: Round): List<Turn> {
        return turns.filter { it.round == round }
    }

    override fun updateTurn(turn: Turn): Turn {
        turns.removeIf { it.round == turn.round && it.turnNumber == turn.turnNumber }
        turns.add(turn)
        return turn
    }

    override fun findCurrentDiceRoll(turn: Turn): DiceRoll? {
        val diceRollRepo = RepositoryDiceRollInMem()
        return diceRollRepo.findByTurn(turn)
    }

}