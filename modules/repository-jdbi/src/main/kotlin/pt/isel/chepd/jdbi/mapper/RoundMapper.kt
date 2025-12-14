package pt.isel.chepd.jdbi.mapper

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.chepd.domain.Match
import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.User
import pt.isel.chepd.domain.Winner
import pt.isel.chepd.jdbi.RepositoryMatchJdbi
import pt.isel.chepd.jdbi.RepositoryUserJdbi
import java.sql.ResultSet
import java.sql.SQLException

class RoundMapper(private val handle: Handle) : RowMapper<Round> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): Round? {
        val md = rs.metaData

        fun hasColumn(name: String) = (1..md.columnCount).any { md.getColumnLabel(it).equals(name, ignoreCase = true) }

        fun getIntAny(
            vararg names: String,
            default: Int = 0,
        ): Int {
            for (n in names) {
                if (hasColumn(n)) return rs.getInt(n)
            }
            return default
        }

        if (!hasColumn("match_id")) return null
        val matchId = rs.getInt("match_id")
        val match: Match = RepositoryMatchJdbi(handle).findById(matchId) ?: return null

        val id = getIntAny("id")
        val roundNumber = getIntAny("round_number", "roundnumber", "round_number")
        val totalAnte = getIntAny("total_ante", "total_Ante", "totalAnte")
        val currentTurn = getIntAny("current_turn", "currentTurn", "currentturn", "current")

        val winners: List<Winner> =
        handle.createQuery("SELECT player_id, hand FROM dbo.round_winners WHERE round_id = :rid")
            .bind("rid", id)
            .map { row, _ ->
                val playerId = row.getInt("player_id")
                val hand = row.getString("hand") ?: ""
                val user = RepositoryUserJdbi(handle).findById(playerId)
                    ?: throw SQLException("User with id $playerId not found for Round with id $id")
                Winner(user = user, hand = hand)
            }
            .list()

        val roundPlayers: List<User> =
            handle.createQuery(
                "SELECT player_id FROM dbo.round_players WHERE round_id = :roundId",
            )
                .bind("roundId", id)
                .mapTo(Int::class.java)
                .list()
                .map { playerId ->
                    RepositoryUserJdbi(handle).findById(playerId)
                        ?: throw SQLException("User with id $playerId not found for Match with id $matchId")
                }

        return Round(
            id = id,
            match = match,
            roundNumber = roundNumber,
            totalAnte = totalAnte,
            currentTurn = currentTurn,
            winner = winners,
            roundPlayers = roundPlayers,
        )
    }
}
