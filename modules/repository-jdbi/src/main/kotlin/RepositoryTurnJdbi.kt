package chepd.repositoryJdbi

import chepd.domain.Round
import chepd.domain.Turn
import chepd.repository.TurnRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet
import javax.swing.tree.RowMapper
/*
class RepositoryTurnJdbi(
    private val handle: Handle,
) : TurnRepository {
    override fun getTurnsByRoundId(roundId: Int): List<Turn> {
        TODO("Not  yet implemented")
    }

    override fun createTurn(
        roundId: Int,
        playerId: Int,
        points: Int,
    ): Turn {
        TODO("Not yet implemented")
    }

    override fun deleteTurn(
        matchId: Int,
        userId: Int,
    ) {
        TODO("Not yet implemented")
    }

    override fun endTurn(
        matchId: Int,
        userId: Int,
    ): Turn {
        TODO("Not yet implemented")
    }

    override fun calculatePoints(): Int {
        TODO("Not yet implemented")
    }

    private class TurnMapper(private val handle: Handle) : RowMapper<Turn> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ) {
            val roundId = rs.getInt("round_id")
            val round: Round =
                RepositoryRoundJdbi(handle).findByMatch()
                    ?: throw IllegalArgumentException("Round with id $roundId not found")
            val playerId = rs.getInt("player_id")
            val turnNumber = rs.getInt("turn_number")
        }
    }
}
*/