package pt.isel.chepd.jdbi.mapper

import org.jdbi.v3.core.mapper.ColumnMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.chepd.domain.PasswordValidationInfo
import java.sql.ResultSet
import java.sql.SQLException

class PasswordValidationInfoMapper : ColumnMapper<PasswordValidationInfo> {
    @Throws(SQLException::class)
    override fun map(
        r: ResultSet,
        columnNumber: Int,
        ctx: StatementContext?,
    ): PasswordValidationInfo {
        val value =
            r.getString(columnNumber)
                ?: throw SQLException("Required column at index $columnNumber is NULL but is required for PasswordValidationInfo")
        return PasswordValidationInfo(value)
    }
}
