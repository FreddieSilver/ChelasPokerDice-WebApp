package pt.isel.chepd.jdbi

import org.jdbi.v3.core.Handle
import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.domain.User
import pt.isel.chepd.jdbi.mapper.TurnMapper
import pt.isel.chepd.repository.TurnRepository

class RepositoryTurnJdbi(
    private val handle: Handle,
) : TurnRepository {
    override fun createTurn(
        round: Round,
        player: User,
        turnNumber: Int,
    ): Turn {
        val id =
            handle.createUpdate("INSERT INTO dbo.turns (round_id, player_id, turn_number) VALUES (:rid, :pid, :tn)")
                .bind("rid", round.id)
                .bind("pid", player.id)
                .bind("tn", turnNumber)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()
        return Turn(id, round, player, turnNumber)
    }

    override fun findByRound(
        round: Round,
        turnNumber: Int,
    ): Turn? {
        return handle.createQuery(
            """
                SELECT * FROM dbo.turns 
                WHERE round_id = :rid AND turn_number = :tn
                """,
        )
            .bind("rid", round.id)
            .bind("tn", turnNumber)
            .map(TurnMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun findAllByRound(round: Round): List<Turn> {
        return handle.createQuery(
            """
                SELECT * FROM dbo.turns 
                WHERE round_id = :rid
                """,
        )
            .bind("rid", round.id)
            .map(TurnMapper(handle))
            .list()
    }

    override fun updateTurn(turn: Turn): Turn {
        handle.createUpdate(
            """
                UPDATE dbo.turns 
                SET turn_number = :tn 
                WHERE round_id = :rid AND player_id = :pid
                """,
        )
            .bind("rid", turn.round.id)
            .bind("pid", turn.player.id)
            .bind("tn", turn.turnNumber)
            .execute()
        return turn
    }
}
