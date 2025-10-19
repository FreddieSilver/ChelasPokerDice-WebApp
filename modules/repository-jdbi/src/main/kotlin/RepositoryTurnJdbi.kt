package chepd.repositoryJdbi

import chepd.domain.Round
import chepd.domain.Turn
import chepd.domain.User
import chepd.repository.TurnRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet

class RepositoryTurnJdbi(
    private val handle: Handle,
) : TurnRepository {
    override fun createTurn(
        round: Round,
        player: User,
        turnNumber: Int
    ): Turn {
        handle.createUpdate("INSERT INTO dbo.turn (round_id, player_id, turn_number) VALUES (:rid, :pid, :tn)")
            .bind("rid", round.id)
            .bind("pid", player.id)
            .bind("tn", turnNumber)
            .execute()
        return Turn(round, player, turnNumber)
    }

    override fun findByRound(
        round: Round,
        turnNumber: Int
    ): Turn? {
        return handle.createQuery(
            """
                SELECT * FROM dbo.turn 
                WHERE round_id = :rid AND turn_number = :tn
                """)
            .bind("rid", round.id)
            .bind("tn", turnNumber)
            .map(TurnMapper(handle))
            .findOne()
            .orElse(null)

    }

    override fun findAllByRound(round: Round): List<Turn>? {
        return handle.createQuery(
            """
                SELECT * FROM dbo.turn 
                WHERE round_id = :rid
                """)
            .bind("rid", round.id)
            .map(TurnMapper(handle))
            .list()
    }

    override fun updateTurn(turn: Turn): Turn {
        handle.createUpdate(
            """
                UPDATE dbo.turn 
                SET turn_number = :tn 
                WHERE round_id = :rid AND player_id = :pid
                """
        )
            .bind("rid", turn.round.id)
            .bind("pid", turn.player.id)
            .bind("tn", turn.turnNumber)
            .execute()
        return turn
    }

    private class TurnMapper(private val handle: Handle) : org.jdbi.v3.core.mapper.RowMapper<Turn> {
        override fun map(rs: ResultSet, ctx: StatementContext): Turn? {
            val roundId = rs.getInt("round_id")
            val playerId = rs.getInt("player_id")

            val round: Round = RepositoryRoundJdbi(handle).findById(roundId) ?: return null
            val player: User = RepositoryUserJdbi(handle).findById(playerId) ?: return null

            val turnNumber = rs.getInt("turn_number")
            return Turn(round, player, turnNumber)
        }
    }

}
