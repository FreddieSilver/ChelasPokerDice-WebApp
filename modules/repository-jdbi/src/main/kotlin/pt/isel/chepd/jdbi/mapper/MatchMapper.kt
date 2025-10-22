package chepd.repositoryJdbi.pt.isel.chepd.jdbi.mapper

import chepd.domain.pt.isel.chepd.domain.Match
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.RepositoryLobbyJdbi
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.RepositoryUserJdbi
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet
import java.sql.SQLException

import kotlin.jvm.Throws

class MatchMapper(
    private val handle: Handle
):RowMapper<Match> {
    @Throws(SQLException::class)
    override fun map(rs: ResultSet, ctx: StatementContext?): Match {
        val matchId = rs.getInt("id")
        val lobbyId = rs.getInt("lobby_id")
        val lobby = RepositoryLobbyJdbi(handle).findById(lobbyId)
            ?: throw SQLException("Lobby with id $lobbyId not found for Match with id $matchId")
        val createdAt = rs.getTimestamp("created_at").toLocalDateTime()
        val currRound = rs.getInt("current_round")
        val status = rs.getString("status")


        val roundPlayers: List<User> = handle.createQuery(
            "SELECT player_id FROM dbo.match_players WHERE match_id = :matchId"
        )
            .bind("matchId", matchId)
            .mapTo(Int::class.java)
            .list()
            .map { playerId -> RepositoryUserJdbi(handle).findById(playerId)
                ?: throw SQLException("User with id $playerId not found for Match with id $matchId")
            }


        return Match(
            id = matchId,
            lobby = lobby,
            status = Status.valueOf(status.uppercase()),
            currentRound = currRound,
            createdAt = createdAt,
            roundPlayers = roundPlayers
        )
    }

}