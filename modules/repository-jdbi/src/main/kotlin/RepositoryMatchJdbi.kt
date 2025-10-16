package chepd.repositoryJdbi

import chepd.domain.Lobby
import chepd.domain.Match
import chepd.domain.Status
import chepd.domain.User
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet

class RepositoryMatchJdbi(
    private val handle: Handle,
    private val lobbyRepository: LobbyRepository
) : MatchRepository {
    override fun createMatch(
        lobby: Lobby,
        status: Status,
        currentRound: Int,
        createdAt: java.time.LocalDateTime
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
        return Match(id = id, lobby = lobby, status = status, currentRound = currentRound, createdAt = createdAt, List<User>())
    }

    override fun updateMatch(match: Match): Match {
        TODO("Not yet implemented")
    }

    override fun findById(id: Int): Match? {
        return handle
            .createQuery("SELECT * FROM dbo.match WHERE id = :id")
            .bind("id", id)
            .map(MatchMapper(lobbyRepository))
            .findOne()
            .orElse(null)
    }

    override fun findAll(): List<Match> {
        return handle
            .createQuery("SELECT * FROM dbo.match")
            .map(MatchMapper(lobbyRepository))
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

    private class MatchMapper(
        private val lobbyRepository: LobbyRepository
    ) : RowMapper<Match> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): Match {
            val lobbyId = rs.getInt("lobby_id")
            val lobby = lobbyRepository.findById(lobbyId)
                ?: throw IllegalArgumentException("Lobby with id $lobbyId not found")

            return Match(
                id = rs.getInt("id"),
                lobby = lobby,
                status = Status.valueOf(rs.getString("status")),
                currentRound = rs.getInt("current_round"),
                createdAt = rs.getObject("created_at", java.time.LocalDateTime::class.java)
            )
        }
    }
}