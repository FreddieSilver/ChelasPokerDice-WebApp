package pt.isel.chepd.jdbi

import org.jdbi.v3.core.Handle
import pt.isel.chepd.domain.Match
import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.User
import pt.isel.chepd.domain.Winner
import pt.isel.chepd.jdbi.mapper.RoundMapper
import pt.isel.chepd.repository.RoundRepository
import kotlin.collections.isNotEmpty

class RepositoryRoundJdbi(
    private val handle: Handle,
) : RoundRepository {
    override fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<Winner>,
        roundPlayers: List<User>,
    ): Round {
        val id =
            handle.createUpdate(
                """
                INSERT INTO dbo.rounds (match_id, round_number, total_ante, current_turn)
                VALUES (:matchId, :roundNumber, :totalAnte, :currentTurn)
                """.trimIndent(),
            )
                .bind("matchId", match.id)
                .bind("roundNumber", roundNumber)
                .bind("totalAnte", totalAnte)
                .bind("currentTurn", currentTurn)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()

        if (winner.isNotEmpty()) {
            val winInsert =
                handle.createUpdate(
                    """
                    INSERT INTO dbo.round_winners (round_id, player_id, hand)
                    VALUES (:roundId, :playerId, :hand)
                    """.trimIndent(),
                )
            for (u in winner) {
                winInsert.bind("roundId", id)
                    .bind("playerId", u.user.id)
                    .bind("hand", u.hand)
                    .execute()
            }
        }

        if (roundPlayers.isNotEmpty()) {
            val playerInsert =
                handle.createUpdate(
                    """
                    INSERT INTO dbo.round_players (round_id, player_id)
                    VALUES (:roundId, :playerId)
                    """.trimIndent(),
                )
            for (u in roundPlayers) {
                playerInsert.bind("roundId", id)
                    .bind("playerId", u.id)
                    .execute()
            }
        }
        return Round(
            id = id,
            match = match,
            roundNumber = roundNumber,
            totalAnte = totalAnte,
            currentTurn = currentTurn,
            winner = winner,
            roundPlayers = roundPlayers,
        )
    }

    override fun updateRound(round: Round): Round {
        handle.createUpdate(
            """
        UPDATE dbo.rounds
        SET total_ante = :totalAnte, current_turn = :currentTurn
        WHERE id = :id
        """,
        )
            .bind("id", round.id)
            .bind("totalAnte", round.totalAnte)
            .bind("currentTurn", round.currentTurn)
            .execute()

        handle.createUpdate("DELETE FROM dbo.round_winners WHERE round_id = :roundId")
            .bind("roundId", round.id)
            .execute()
        if (round.winner.isNotEmpty()) {
            val winInsert =
                handle.createUpdate(
                    """
                    INSERT INTO dbo.round_winners (round_id, player_id, hand)
                    VALUES (:roundId, :playerId, :hand)
                    """.trimIndent(),
                )
            for (u in round.winner) {
                winInsert.bind("roundId", round.id)
                    .bind("playerId", u.user.id)
                    .bind("hand", u.hand)
                    .execute()
            }
        }

        // Replace round players for this round
        handle.createUpdate("DELETE FROM dbo.round_players WHERE round_id = :roundId")
            .bind("roundId", round.id)
            .execute()
        if (round.roundPlayers.isNotEmpty()) {
            val playerInsert =
                handle.createUpdate(
                    """
                    INSERT INTO dbo.round_players (round_id, player_id)
                    VALUES (:roundId, :playerId)
                    """.trimIndent(),
                )
            for (u in round.roundPlayers) {
                playerInsert.bind("roundId", round.id)
                    .bind("playerId", u.id)
                    .execute()
            }
        }

        return round
    }

    override fun findByMatch(
        matchId: Int,
        roundNumber: Int,
    ): Round? {
        return handle.createQuery(
            """
            SELECT * FROM dbo.rounds
            WHERE match_id = :matchId AND round_number = :roundNumber
            """.trimIndent(),
        )
            .bind("matchId", matchId)
            .bind("roundNumber", roundNumber)
            .map(RoundMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun findAllByMatch(matchId: Int): List<Round> {
        return handle.createQuery(
            """
            SELECT * FROM dbo.rounds
            WHERE match_id = :matchId
            """.trimIndent(),
        )
            .bind("matchId", matchId)
            .map(RoundMapper(handle))
            .list()
    }

    override fun findById(id: Int): Round? {
        return handle.createQuery(
            """
            SELECT * FROM dbo.rounds
            WHERE id = :id
            """.trimIndent(),
        )
            .bind("id", id)
            .map(RoundMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun clear() {
        handle
            .createUpdate("DELETE FROM dbo.round_winners")
            .execute()
        handle
            .createUpdate("DELETE FROM dbo.round_players")
            .execute()
        handle
            .createUpdate("DELETE FROM dbo.rounds")
            .execute()
    }
}
