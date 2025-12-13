package pt.isel.chepd.jdbi.mapper

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.DiceRoll
import java.sql.ResultSet

class DiceRollMapper(
    handle: Handle,
) : RowMapper<DiceRoll> {
    private val turnMapper = TurnMapper(handle)

    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): DiceRoll {
        val arr = rs.getArray("faces")?.array as? Array<*>
        val faces = arr?.map { DiceFace.valueOf(it.toString()) } ?: emptyList()
        return DiceRoll(
            id = rs.getInt("id"),
            turn = turnMapper.map(rs, ctx)!!,
            rollNumber = rs.getInt("roll_number"),
            faces = faces,
        )
    }
}
