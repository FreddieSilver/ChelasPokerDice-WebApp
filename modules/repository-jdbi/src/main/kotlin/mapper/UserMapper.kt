package chepd.repositoryJdbi.mapper

import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.User
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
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
        )
}