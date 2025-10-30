package pt.isel.chepd.mem


import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.domain.User
import pt.isel.chepd.repository.TurnRepository

class RepositoryTurnInMem() : TurnRepository {
    private val turns = mutableListOf<Turn>()
    private var nextId = 1

    override fun createTurn(
        round: Round,
        player: User,
        turnNumber: Int,
    ): Turn {
        val turn =
            Turn(
                id = nextId++,
                round = round,
                player = player,
                turnNumber = turnNumber,
            )
        turns.add(turn)
        return turn
    }

    override fun findByRound(
        round: Round,
        turnNumber: Int,
    ): Turn? {
        return turns.firstOrNull { it.round.id == round.id && it.turnNumber == turnNumber }
    }

    override fun findAllByRound(round: Round): List<Turn> {
        return turns.filter { it.round.id == round.id }
    }

    override fun updateTurn(turn: Turn): Turn {
        turns.removeIf { it.id == turn.id }
        turns.add(turn)
        return turn
    }

}
