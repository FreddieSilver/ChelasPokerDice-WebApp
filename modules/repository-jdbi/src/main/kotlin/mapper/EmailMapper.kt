package chepd.repositoryJdbi.mapper

import chepd.domain.Email
import chepd.domain.Name
import org.jdbi.v3.core.mapper.ColumnMapper
import org.jdbi.v3.core.statement.StatementContext
import java.sql.ResultSet
import java.sql.SQLException

class EmailMapper : ColumnMapper<Email> {
    @Throws(SQLException::class)
    override fun map(r: ResultSet, columnNumber: Int, ctx: StatementContext?): Email {
        val v = r.getString(columnNumber) ?: throw SQLException("Column at index $columnNumber is NULL but required for Email")
        return Email(v)
    }
}