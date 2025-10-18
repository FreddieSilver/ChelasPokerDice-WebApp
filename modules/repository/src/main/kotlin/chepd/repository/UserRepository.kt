package chepd.repository

import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.PlayerStats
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

    fun findByEmail(email: String): User?

    fun updateUser(user: User): User

    fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>?

    fun createToken(
        token: Token,
        maxTokens: Int,
    ): Token

    fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    )

    fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int

    fun findPlayerStats(userId: Int): PlayerStats?

    fun updatePlayerStats(playerStats: PlayerStats): PlayerStats
}
