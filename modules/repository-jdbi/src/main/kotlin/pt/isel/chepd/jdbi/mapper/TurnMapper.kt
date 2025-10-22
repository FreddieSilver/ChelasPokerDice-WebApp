package chepd.repositoryJdbi.pt.isel.chepd.jdbi.mapper

import chepd.domain.pt.isel.chepd.domain.Round
import chepd.domain.pt.isel.chepd.domain.Turn
import chepd.domain.pt.isel.chepd.domain.User
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.RepositoryRoundJdbi
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.RepositoryUserJdbi
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet

class TurnMapper(private val handle: Handle) : RowMapper<Turn> {
    override fun map(rs: ResultSet, ctx: StatementContext): Turn? {
        val roundId = rs.getInt("round_id")
        val playerId = rs.getInt("player_id")

        val round: Round = RepositoryRoundJdbi(handle).findById(roundId) ?: return null
        val player: User = RepositoryUserJdbi(handle).findById(playerId) ?: return null

        val turnNumber = rs.getInt("turn_number")
        return Turn(round, player, turnNumber)
    }
}