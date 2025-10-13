package chepd.repository

import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.Token
import chepd.domain.TokenValidationInfo
import chepd.domain.User
import java.time.Instant

interface UserRepository : Repository<User> {
    fun createUser(
        name: Name,
        email: Email,
        password: PasswordValidationInfo,
    ): User

    override fun findById(id: Int): User?

    fun findByEmail(email: String): User?

    fun updateUser(user: User): User

    fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>?

    fun createToken(
        token: Token,
        maxTokens: Int,
    )

    fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    )

    fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int
}
