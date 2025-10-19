package chepd.repositoryJdbi.utils

import chepd.domain.*
import org.jdbi.v3.core.mapper.reflect.ColumnName
import java.time.Instant

data class UserAndTokenModel(
    val id: Int,
    val name: Name,
    val email: Email,
    @ColumnName("password_validation")
    val password: PasswordValidationInfo,
    @ColumnName("token_validation")
    val tokenValidation: TokenValidationInfo,
    @ColumnName("created_at")
    val createdAt: Long,
    @ColumnName("last_used_at")
    val lastUsedAt: Long,
) {
    val userAndToken: Pair<User, Token>
        get() =
            Pair(
                User(id, name, email, password),
                Token(
                    tokenValidation,
                    id,
                    Instant.ofEpochSecond(createdAt),
                    Instant.ofEpochSecond(lastUsedAt),
                ),
            )
}