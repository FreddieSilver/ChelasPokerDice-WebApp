package pt.isel.chepd.repository

import chepd.domain.pt.isel.chepd.domain.*
import java.time.Instant

interface UserRepository : Repository<User> {
    fun createUser(
        name: Name,
        email: Email,
        password: PasswordValidationInfo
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

    fun createInvitation(invitation: Invitation): Invitation

    fun findInvitationByCode(code: String): Invitation?
}
