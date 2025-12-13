package pt.isel.chepd.jdbi.mapper

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.chepd.domain.Match
import pt.isel.chepd.domain.Status
import pt.isel.chepd.jdbi.RepositoryLobbyJdbi
import java.sql.ResultSet
import java.sql.SQLException

class MatchMapper(
    private val handle: Handle,
) : RowMapper<Match> {
    @Throws(SQLException::class)
    override fun map(
        rs: ResultSet,
        ctx: StatementContext?,
    ): Match {
        val matchId = rs.getInt("id")
        val lobbyId = rs.getInt("lobby_id")
        val lobby =
            RepositoryLobbyJdbi(handle).findById(lobbyId)
                ?: throw SQLException("Lobby with id $lobbyId not found for Match with id $matchId")
        val createdAt = rs.getTimestamp("created_at").toLocalDateTime()
        val currRound = rs.getInt("current_round")
        val status = rs.getString("status")

        return Match(
            id = matchId,
            lobby = lobby,
            status = Status.valueOf(status.uppercase()),
            currentRound = currRound,
            createdAt = createdAt,
        )
    }
}
