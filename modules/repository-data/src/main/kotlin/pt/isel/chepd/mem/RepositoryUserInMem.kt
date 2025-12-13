package pt.isel.chepd.mem

import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Invitation
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.PlayerStats
import pt.isel.chepd.domain.Token
import pt.isel.chepd.domain.TokenValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.repository.UserRepository
import java.time.Instant
import java.time.LocalDateTime

class RepositoryUserInMem : UserRepository {
    private val users =
        mutableListOf(
            User(
                id = 0,
                name = Name("admin"),
                email = Email("admin@admin.com"),
                passwordValidationInfo = PasswordValidationInfo("$2a$10\$y3zgD0zQvSdTIFWqxnO8uOxdh04h2k3A5YUWNJtHbJOQjOwkK08Hy"),
                balance = 9999,
            ),
        )
    private var nextId = 1
    private val tokens = mutableListOf<Token>()
    private val invitations = mutableListOf(Invitation("invite", LocalDateTime.now()))
    private val playerStats = mutableListOf<PlayerStats>()

    override fun createUser(
        name: Name,
        email: Email,
        password: PasswordValidationInfo,
    ): User =
        User(
            id = nextId++,
            name = name,
            email = email,
            passwordValidationInfo = password,
        ).also {
            users.add(it)
            createPlayerStats(it)
        }

    override fun findByEmail(email: String): User? = users.firstOrNull { it.email.email == email }

    override fun updateUser(user: User): User {
        update(user)
        return user
    }

    override fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>? =
        tokens.firstOrNull { it.tokenValidationInfo == tokenValidationInfo }?.let {
            val user = findById(it.userId)
            requireNotNull(user)
            user to it
        }

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ): Token {
        val nrOfTokens = tokens.count { it.userId == token.userId }

        // Remove the oldest token if we have achieved the maximum number of tokens
        if (nrOfTokens >= maxTokens) {
            tokens
                .filter { it.userId == token.userId }
                .minByOrNull { it.lastUsedAt }!!
                .also { tk -> tokens.removeIf { it.tokenValidationInfo == tk.tokenValidationInfo } }
        }
        tokens.add(token)
        return token
    }

    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ) {
        tokens.removeIf { it.tokenValidationInfo == token.tokenValidationInfo }
        token.lastUsedAt = now
        tokens.add(token)
    }

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int {
        val count = tokens.count { it.tokenValidationInfo == tokenValidationInfo }
        tokens.removeAll { it.tokenValidationInfo == tokenValidationInfo }
        return count
    }

    private fun createPlayerStats(user: User): PlayerStats {
        val stats =
            PlayerStats(
                player = user,
                gamesPlayed = 0,
                gamesWon = 0,
                roundsPlayed = 0,
                roundsWon = 0,
                totalEarnings = 0,
            )
        playerStats.add(stats)
        return stats
    }

    override fun findPlayerStats(userId: Int): PlayerStats? {
        return playerStats.firstOrNull { it.player.id == userId }
    }

    override fun updatePlayerStats(playerStats: PlayerStats): PlayerStats {
        this.playerStats.removeIf { it.player.id == playerStats.player.id }
        this.playerStats.add(playerStats)
        return playerStats
    }

    override fun createInvitation(invitation: Invitation): Invitation {
        this.invitations.add(invitation)
        return invitation
    }

    override fun findInvitationByCode(code: String): Invitation? {
        this.invitations.find { it.code == code }?.let {
            return it
        }
        return null
    }

    override fun findById(id: Int): User? = users.firstOrNull { it.id == id }

    override fun findAll(): List<User> = users.toList()

    override fun update(entity: User) {
        users.removeIf { it.id == entity.id }
        users.add(entity)
    }

    override fun deleteById(id: Int) {
        users.removeIf { it.id == id }
    }

    override fun clear() {
        tokens.clear()
        users.clear()
    }
}
