package chepd.repositoryJdbi

import chepd.domain.Lobby
import chepd.domain.Match
import chepd.domain.Status
import chepd.domain.User
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.mapper.reflect.ColumnName
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet
import java.time.LocalDateTime

class RepositoryMatchJdbi(
    private val handle: Handle,
) : MatchRepository {
    override fun createMatch(
        lobby: Lobby,
        status: Status,
        currentRound: Int,
        createdAt: LocalDateTime
    ): Match {
        val id = handle
            .createUpdate(
                """
                INSERT INTO dbo.match (lobby_id, status, current_round, created_at)
                VALUES (:lobbyId, :status, :currentRound, :createdAt)
                """.trimIndent(),
            )
            .bind("lobbyId", lobby.id)
            .bind("status", status.name)
            .bind("currentRound", currentRound)
            .bind("createdAt", createdAt)
            .executeAndReturnGeneratedKeys()
            .mapTo(Int::class.java)
            .one()
        return Match(
            id = id,
            lobby = lobby,
            status = status,
            currentRound = currentRound,
            createdAt = createdAt,
            roundPlayers = emptyList()
        )
    }

    override fun updateMatch(match: Match): Match {
        handle.createUpdate(
            """
        UPDATE dbo.match
        SET status = :status,
            current_round = :currentRound
        WHERE id = :id
        """
        )
            .bind("id", match.id)
            .bind("status", match.status.name)
            .bind("currentRound", match.currentRound)
            .execute()

        // Update round_players: remove old, insert new
        handle.createUpdate("DELETE FROM dbo.round_players WHERE match_id = :matchId")
            .bind("matchId", match.id)
            .execute()

        match.roundPlayers.forEach { user ->
            handle.createUpdate(
                "INSERT INTO dbo.round_players (match_id, user_id) VALUES (:matchId, :userId)"
            )
                .bind("matchId", match.id)
                .bind("userId", user.id)
                .execute()
        }

        return match
    }

    override fun findById(id: Int): Match? {
        return handle
            .createQuery(
                """
            SELECT m.*, l.*, u.*, 
                   rp.user_id AS player_user_id
            FROM dbo.match m
            JOIN dbo.lobbies l ON m.lobby_id = l.id
            JOIN dbo.users u ON l.owner_id = u.id
            LEFT JOIN dbo.round_players rp ON m.id = rp.match_id
            WHERE m.id = :id
            """
            )
            .bind("id", id)
            .map(MatchMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun findAll(): List<Match> {
        return handle
            .createQuery("SELECT * FROM match")
            .map(MatchMapper(handle))
            .list()
    }

    override fun save(entity: Match) {
        handle
            .createUpdate(
                """
                UPDATE dbo.match
                SET lobby_id = :lobbyId, 
                    status = :status, 
                    current_round = :currentRound,
                    created_at = :createdAt
                WHERE id = :id
                """
            )
            .bind("id", entity.id)
            .bind("lobbyId", entity.lobby.id)
            .bind("status", entity.status.name)
            .bind("currentRound", entity.currentRound)
            .bind("createdAt", entity.createdAt)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.match WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle
            .createUpdate("DELETE FROM dbo.match")
            .execute()
    }

    override fun findByLobbyId(lobbyId: Int): Match? {
        return handle
            .createQuery(
                """
            SELECT m.*, l.*, u.*,
                   rp.user_id AS player_user_id
            FROM dbo.match m
            JOIN dbo.lobbies l ON m.lobby_id = l.id
            JOIN dbo.users u ON l.owner_id = u.id
            LEFT JOIN dbo.round_players rp ON m.id = rp.match_id
            WHERE m.lobby_id = :lobbyId
            """
            )
            .bind("lobbyId", lobbyId)
            .map(MatchMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun addRoundPlayer(matchId: Int, userId: Int): Match? {
        TODO("Not yet implemented")
    }

    private class MatchMapper(private val handle: Handle) : RowMapper<Match> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): Match {
            val lobbyId = rs.getInt("lobby_id")
            val lobby = RepositoryLobbyJdbi(handle).findById(lobbyId)!!

            // Fetch round players
            val roundPlayers = mutableListOf<User>()
            val playerUserId = rs.getObject("player_user_id") as Int?
            if (playerUserId != null) {
                val user = RepositoryUserJdbi(handle).findById(playerUserId)
                if (user != null) {
                    roundPlayers.add(user)
                }
            }

            return Match(
                id = rs.getInt("id"),
                lobby = lobby,
                status = Status.valueOf(rs.getString("status")),
                currentRound = rs.getInt("current_round"),
                createdAt = rs.getObject("created_at", LocalDateTime::class.java),
                roundPlayers = roundPlayers
            )
        }

    }
}