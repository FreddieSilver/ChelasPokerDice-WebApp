package chepd.repositoryJdbi

import chepd.domain.Turn
import chepd.repository.TurnRepository
import org.jdbi.v3.core.Handle

class RepositoryTurnJdbi(
    private val handle: Handle
) : TurnRepository {
    override fun getTurnsByRoundId(roundId: Int): List<Turn> {
        TODO("Not yet implemented")
    }

    override fun createTurn(roundId: Int, playerId: Int, points: Int): Turn {
        TODO("Not yet implemented")
    }

    override fun deleteTurn(matchId: Int, userId: Int) {
        TODO("Not yet implemented")
    }

    override fun endTurn(matchId: Int, userId: Int): Turn {
        TODO("Not yet implemented")
    }

    override fun calculatePoints(): Int {
        TODO("Not yet implemented")
    }

}