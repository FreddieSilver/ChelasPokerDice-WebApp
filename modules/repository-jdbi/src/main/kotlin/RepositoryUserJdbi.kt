package chepd.repositoryJdbi

import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.PlayerStats
import chepd.domain.Token
import chepd.domain.TokenValidationInfo
import chepd.domain.User
import chepd.repository.UserRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import org.slf4j.LoggerFactory
import java.sql.ResultSet
import java.time.Instant

class RepositoryUserJdbi(
    private val handle: Handle,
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
            ).bind("name", entity.name)
            .bind("email", entity.email)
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
        handle.createUpdate("DELETE FROM dbo.Tokens").execute()
        handle.createUpdate("DELETE FROM dbo.users").execute()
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
            INSERT INTO dbo.users (name, email, password_validation) 
            VALUES (:name, :email, :password_validation)
            RETURNING id
            """,
                ).bind("name", name)
                .bind("email", email)
                .bind("password_validation", password.validationInfo)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()

        return User(id, name, email, password)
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
            """
            )
            .bind("name", user.name)
            .bind("email", user.email)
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
            .bind("created_at", token.createdAt.epochSecond)
            .bind("last_used_at", token.lastUsedAt.epochSecond)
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
            ).bind("last_used_at", now.epochSecond)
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

    override fun findPlayerStats(userId: Int): PlayerStats? {
        return handle
            .createQuery(
                """
                SELECT ps.player_id, ps.games_played, ps.games_won, ps.total_earnings
                FROM dbo.PlayerStats ps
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
                    totalEarnings = rs.getInt("total_earnings"),
                    roundsWon = rs.getInt("rounds_won"),
                    roundsPlayed = rs.getInt("rounds_played"),
                )
            }
            .findOne()
            .orElse(null)
    }

    override fun updatePlayerStats(playerStats: PlayerStats): PlayerStats {
        handle
            .createUpdate(
                """
                UPDATE dbo.PlayerStats 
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

    private class UserMapper : RowMapper<User> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): User =
            User(
                id = rs.getInt("id"),
                name = Name(rs.getString("name")),
                email = Email(rs.getString("email")),
                passwordValidationInfo = PasswordValidationInfo(rs.getString("password")),
            )
    }

    private data class UserAndTokenModel(
        val id: Int,
        val name: Name,
        val email: Email,
        val password: PasswordValidationInfo,
        val tokenValidation: TokenValidationInfo,
        val createdAt: Long,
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

    companion object {
        private val logger = LoggerFactory.getLogger(RepositoryUserJdbi::class.java)
    }
}
