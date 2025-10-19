package chepd.repositoryJdbi.mapper

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.repositoryJdbi.RepositoryUserJdbi
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.ColumnMapper
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet
import java.sql.SQLException
import kotlin.jvm.Throws
import kotlin.math.round

class LobbyMapper(
    private val handle: Handle
):RowMapper<Lobby> {

    private val userMapper = UserMapper()

    @Throws(SQLException::class)
    override fun map(rs: ResultSet, ctx: StatementContext?): Lobby {
        val lobbyId = rs.getInt("id")
        val name = Name(rs.getString("name"))
        val description = Description(rs.getString("description"))
        val expectedUsers = rs.getInt("expected_users")
        val rounds = rs.getInt("rounds")
        val timePerRound = rs.getInt("time_per_round")
        val createdAt = rs.getTimestamp("created_at").toInstant()

        val ownerId = rs.getInt("owner_id")
        val owner = RepositoryUserJdbi(handle).findById(ownerId)!!

        val players = handle.createQuery("SELECT player_id FROM dbo.lobby_players WHERE lobby_id = :lobby_id")
            .bind("lobby_id", lobbyId)
            .map { playerRs, _ -> playerRs.getInt("player_id") }
            .list()
            .map { playerId -> RepositoryUserJdbi(handle).findById(playerId)!! }
        return Lobby(
            id = lobbyId,
            expectedUsers = expectedUsers,
            owner = owner,
            players = players,
            rounds = rounds,
            timePerRound = timePerRound,
            name = name,
            description = description,
            createdAt = createdAt
        )
    }
}