package pt.isel.chepd.jdbi.mapper

import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.User
import java.sql.ResultSet

class UserMapper : RowMapper<User> {
    override fun map(
        rs: ResultSet,
        ctx: StatementContext,
    ): User =
        User(
            id = rs.getInt("id"),
            name = Name(rs.getString("name")),
            email = Email(rs.getString("email")),
            passwordValidationInfo = PasswordValidationInfo(rs.getString("password_validation")),
            balance = rs.getInt("balance"),
        )
}
