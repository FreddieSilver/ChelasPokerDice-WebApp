package chepd.repositoryJdbi

import chepd.domain.Match
import chepd.domain.Round
import chepd.domain.User
import chepd.repository.RoundRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet

class RepositoryRoundJdbi (
    private val handle: Handle
): RoundRepository{
    override fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<User>
    ): Round {
        handle.createUpdate(
            """
            INSERT INTO dbo.round (match_id, round_number, total_Ante)
            VALUES (:matchId, :roundNumber, :totalAnte)
            """.trimIndent()
        )
            .bind("matchId", match.id)
            .bind("roundNumber", roundNumber)
            .bind("totalAnte", totalAnte)
            .execute()
        return Round(
            match = match,
            roundNumber = roundNumber,
            totalAnte = totalAnte,
            winner = winner,
            currentTurn = currentTurn
        )
    }

    override fun updateRound(round: Round): Round {
        handle.createUpdate(
            """
        UPDATE dbo.round
        SET total_Ante = :totalAnte
        WHERE match_id = :matchId AND round_number = :roundNumber
        """
        )
            .bind("matchId", round.match.id)
            .bind("roundNumber", round.roundNumber)
            .bind("totalAnte", round.totalAnte)
            .execute()
        return round
    }

    override fun findByMatch(matchId: Int, roundNumber: Int): Round? {
        return handle.createQuery(
            """
            SELECT * FROM dbo.round
            WHERE match_id = :matchId AND round_number = :roundNumber
            """.trimIndent()
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .map(RoundMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun findAllByMatch(matchId: Int): List<Round>? {
        return handle.createQuery(
            """
            SELECT * FROM dbo.round
            WHERE match_id = :matchId
            """.trimIndent()
        )
            .bind("matchId", matchId)
            .map(RoundMapper(handle))
            .list()
    }

    override fun clear() {
        handle
            .createUpdate("DELETE FROM dbo.round")
            .execute()
    }

    override fun startNewRound(matchId: Int): Round {
        TODO("Not yet implemented")
    }

    override fun endRound(roundNumber: Int): Round {
        TODO("Not yet implemented")
    }

    private class RoundMapper(private val handle: Handle) : RowMapper<Round> {
        override fun map(rs: ResultSet, ctx: StatementContext): Round {
            val matchId = rs.getInt("match_id")
            val match: Match = RepositoryMatchJdbi(handle).findById(matchId)
                ?: throw IllegalStateException("Match with id $matchId not found while mapping Round")

            return Round(
                match = match,
                roundNumber = rs.getInt("round_number"),
                totalAnte = rs.getInt("total_Ante"),
                winner = emptyList(),
                currentTurn = rs.getInt("current_turn")
            )
        }
    }
}