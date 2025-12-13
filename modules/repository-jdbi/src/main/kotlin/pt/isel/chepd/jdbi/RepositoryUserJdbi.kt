package pt.isel.chepd.jdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import org.jdbi.v3.core.statement.StatementContext
import org.slf4j.LoggerFactory
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Invitation
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.PlayerStats
import pt.isel.chepd.domain.Token
import pt.isel.chepd.domain.TokenValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.jdbi.mapper.UserMapper
import pt.isel.chepd.jdbi.utils.UserAndTokenModel
import pt.isel.chepd.repository.UserRepository
import java.sql.ResultSet
import java.time.Instant

class RepositoryUserJdbi(
    private val handle: Handle,
    private val startingValue: Int = 100,
) : UserRepository {
    override fun findById(id: Int): User? =
        handle
            .createQuery("SELECT * FROM dbo.users WHERE id = :id")
            .bind("id", id)
            .map(UserMapper())
            .findOne()
            .orElse(null)

    override fun findAll(): List<User> =
        handle
            .createQuery("SELECT * FROM dbo.users")
            .map(UserMapper())
            .list()

    override fun update(entity: User) {
        handle
            .createUpdate(
                """
            UPDATE dbo.users 
            SET name = :name, email = :email 
            WHERE id = :id
            """,
            ).bind("name", entity.name.name)
            .bind("email", entity.email.email)
            .bind("id", entity.id)
            .execute()
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.users WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("TRUNCATE TABLE dbo.users RESTART IDENTITY CASCADE").execute()
    }

    override fun createUser(
        name: Name,
        email: Email,
        password: PasswordValidationInfo,
    ): User {
        val id =
            handle
                .createUpdate(
                    """
            INSERT INTO dbo.users (name, email, password_validation, balance) 
            VALUES (:name, :email, :password_validation, :balance)
            RETURNING id
            """,
                ).bind("name", name.name)
                .bind("email", email.email)
                .bind("password_validation", password.validationInfo)
                .bind ("balance", startingValue)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()
        createPlayerStats(id)
        return User(id, name, email, password, startingValue)
    }

    override fun findByEmail(email: String): User? =
        handle
            .createQuery("SELECT * FROM dbo.users WHERE email = :email")
            .bind("email", email)
            .map(UserMapper())
            .findOne()
            .orElse(null)

    override fun updateUser(user: User): User {
        handle.createUpdate(
            """
            UPDATE dbo.users
            SET name = :name,
                email = :email,
                balance = :balance
            WHERE id = :id
            """,
        )
            .bind("name", user.name.name)
            .bind("email", user.email.email)
            .bind("balance", user.balance)
            .bind("id", user.id)
            .execute()
        return user
    }

    override fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>? =
        handle
            .createQuery(
                """
                select id, name, email, password_validation, token_validation, created_at, last_used_at
                from dbo.Users as users 
                inner join dbo.Tokens as tokens 
                on users.id = tokens.user_id
                where token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .mapTo<UserAndTokenModel>()
            .singleOrNull()
            ?.userAndToken

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ): Token {
        // Delete the oldest token when achieved the maximum number of tokens
        val deletions =
            handle
                .createUpdate(
                    """
                    delete from dbo.Tokens 
                    where user_id = :user_id 
                        and token_validation in (
                            select token_validation from dbo.Tokens where user_id = :user_id 
                                order by last_used_at desc offset :offset
                        )
                    """.trimIndent(),
                ).bind("user_id", token.userId)
                .bind("offset", maxTokens - 1)
                .execute()

        logger.info("{} tokens deleted when creating new token", deletions)

        handle
            .createUpdate(
                """
                insert into dbo.Tokens(user_id, token_validation, created_at, last_used_at) 
                values (:user_id, :token_validation, :created_at, :last_used_at)
                """.trimIndent(),
            ).bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidationInfo.validationInfo)
            .bind("created_at", token.createdAt)
            .bind("last_used_at", token.lastUsedAt)
            .execute()

        return token
    }

    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ) {
        handle
            .createUpdate(
                """
                update dbo.Tokens
                set last_used_at = :last_used_at
                where token_validation = :validation_information
                """.trimIndent(),
            ).bind("last_used_at", now)
            .bind("validation_information", token.tokenValidationInfo.validationInfo)
            .execute()
    }

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int =
        handle
            .createUpdate(
                """
                delete from dbo.Tokens
                where token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .execute()

    private fun createPlayerStats(playerId: Int) {
        handle
            .createUpdate(
                """
                INSERT INTO dbo.player_stats (player_id, games_played, games_won, total_earnings, rounds_won, rounds_played)
                VALUES (:playerId, 0, 0, 0, 0, 0)
                """.trimIndent(),
            )
            .bind("playerId", playerId)
            .execute()
    }

    override fun findPlayerStats(userId: Int): PlayerStats? {
        return handle
            .createQuery(
                """
                SELECT ps.player_id, ps.games_played, ps.games_won, ps.rounds_played, ps.rounds_won, ps.total_earnings
                FROM dbo.player_stats ps
                WHERE ps.player_id = :userId
                """.trimIndent(),
            )
            .bind("userId", userId)
            .map { rs: ResultSet, _: StatementContext ->
                val player =
                    findById(rs.getInt("player_id"))
                        ?: throw IllegalArgumentException("User with id $userId not found")
                PlayerStats(
                    player = player,
                    gamesPlayed = rs.getInt("games_played"),
                    gamesWon = rs.getInt("games_won"),
                    roundsWon = rs.getInt("rounds_won"),
                    roundsPlayed = rs.getInt("rounds_played"),
                    totalEarnings = rs.getInt("total_earnings"),
                )
            }
            .findOne()
            .orElse(null)
    }

    override fun updatePlayerStats(playerStats: PlayerStats): PlayerStats {
        handle
            .createUpdate(
                """
                UPDATE dbo.player_stats 
                SET games_played = :gamesPlayed, 
                    games_won = :gamesWon, 
                    total_earnings = :totalEarnings,
                    rounds_won = :roundsWon,
                    rounds_played = :roundsPlayed
                WHERE player_id = :playerId
                """.trimIndent(),
            )
            .bind("gamesPlayed", playerStats.gamesPlayed)
            .bind("gamesWon", playerStats.gamesWon)
            .bind("totalEarnings", playerStats.totalEarnings)
            .bind("roundsWon", playerStats.roundsWon)
            .bind("roundsPlayed", playerStats.roundsPlayed)
            .bind("playerId", playerStats.player.id)
            .execute()

        return playerStats
    }

    override fun createInvitation(invitation: Invitation): Invitation {
        handle
            .createUpdate(
                """
                INSERT INTO dbo.invitations (code, created_at)
                VALUES (:code, :created_at)
                """.trimIndent(),
            )
            .bind("code", invitation.code)
            .bind("created_at", invitation.createdAt)
            .execute()
        return invitation
    }

    override fun findInvitationByCode(code: String): Invitation? =
        handle
            .createQuery("SELECT code, created_at FROM dbo.invitations WHERE code = :code")
            .bind("code", code)
            .map { rs: ResultSet, _: StatementContext ->
                val ts = rs.getTimestamp("created_at")
                val createdAt = ts.toLocalDateTime()
                Invitation(
                    code = rs.getString("code"),
                    createdAt = createdAt,
                )
            }
            .findOne()
            .orElse(null)

    companion object {
        private val logger = LoggerFactory.getLogger(RepositoryUserJdbi::class.java)
    }
}
