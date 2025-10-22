package pt.isel.chepd.jdbi.utils


import org.jdbi.v3.core.mapper.reflect.ColumnName
import pt.isel.chepd.domain.*
import java.time.Instant

data class UserAndTokenModel(
    val id: Int,
    val name: String,
    val email: String,
    @ColumnName("password_validation")
    val passwordValidation: String,
    @ColumnName("token_validation")
    val tokenValidation: String,
    @ColumnName("created_at")
    val createdAt: Long,
    @ColumnName("last_used_at")
    val lastUsedAt: Long,
) {
    val userAndToken: Pair<User, Token>
        get() = Pair(
            User(id, Name(name), Email(email), PasswordValidationInfo(passwordValidation)),
            Token(
                TokenValidationInfo(tokenValidation),
                id,
                Instant.ofEpochSecond(createdAt),
                Instant.ofEpochSecond(lastUsedAt),
            )
        )
}