package chepd.repositoryJdbi

import chepd.domain.Description
import chepd.domain.Email
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.User
import chepd.repository.LobbyRepository
import org.jdbi.v3.core.Handle
import java.time.Instant

class RepositoryLobbyJdbi(
    private val handle: Handle,
) : LobbyRepository {
    override fun createLobby(
        name: Name,
        description: Description,
        owner: User,
        expectedUsers: Int,
        rounds: Int,
        timePerRound: Int,
        createdAt: Instant,
    ): Lobby {
        val id =
            handle
                .createUpdate(
                    """
                    INSERT INTO dbo.lobbies (name, description, owner_id, expected_users, rounds, time_per_round, created_at)
                    VALUES (:name, :description, :owner_id, :expected_users, :rounds, :time_per_round, :created_at)
                    """.trimIndent(),
                )
                .bind("name", name)
                .bind("description", description)
                .bind("owner_id", owner.id)
                .bind("n_of_users", expectedUsers)
                .bind("rounds", rounds)
                .bind("time_per_round", timePerRound)
                .bind("created_at", createdAt)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()
        handle
            .createUpdate(
                """
                INSERT INTO dbo.lobby_players (lobby_id, player_id)
                VALUES (:lobby_id, :player_id)
                """.trimIndent(),
            )
            .bind("lobby_id", id)
            .bind("player_id", owner.id)
            .execute()

        return Lobby(
            id = id,
            name = name,
            description = description,
            players = listOf(owner),
            owner = owner,
            expectedUsers = expectedUsers,
            rounds = rounds,
            timePerRound = timePerRound,
            createdAt = createdAt,
        )
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.lobbies WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun findById(id: Int): Lobby? {
        val lobbyPlayers =
            handle.createQuery("SELECT * FROM dbo.lobby_players WHERE lobby_id = :lobby_id")
                .bind("lobby_id", id)
                .map { rs, _ -> rs.getInt("player_id") }
                .list()
        val lobby =
            handle
                .createQuery(
                    """
                    SELECT l.*, u.* FROM dbo.lobbies l
                    JOIN dbo.users u ON l.owner_id = u.id
                    WHERE l.id = :id
                    """.trimIndent(),
                )
                .bind("id", id)
                .map { rs, _ ->
                    Lobby(
                        id = rs.getInt("id"),
                        name = Name(rs.getString("name")),
                        description = Description(rs.getString("description")),
                        owner =
                            User(
                                id = rs.getInt("owner_id"),
                                name = Name(rs.getString("u.name")),
                                email = Email(rs.getString("u.email")),
                                passwordValidationInfo = PasswordValidationInfo(rs.getString("u.password_validation")),
                            ),
                        expectedUsers = rs.getInt("n_of_users"),
                        rounds = rs.getInt("rounds"),
                        timePerRound = rs.getInt("time_per_round"),
                        createdAt = rs.getTimestamp("created_at").toInstant(),
                        players =
                            lobbyPlayers.map { playerId ->
                                handle
                                    .createQuery("SELECT * FROM dbo.users WHERE id = :id")
                                    .bind("id", playerId)
                                    .map { userRs, _ ->
                                        User(
                                            id = userRs.getInt("id"),
                                            name = Name(userRs.getString("name")),
                                            email = Email(userRs.getString("email")),
                                            passwordValidationInfo = PasswordValidationInfo(userRs.getString("password_validation")),
                                        )
                                    }
                                    .findOne()
                                    .orElseThrow { IllegalStateException("Player with id $playerId not found") }
                            },
                    )
                }
                .findOne()
                .orElse(null)
        return lobby
    }

    override fun findAll(): List<Lobby> {
        val lobbyPlayers =
            handle.createQuery("SELECT * FROM dbo.lobby_players")
                .map { rs, _ -> Pair(rs.getInt("lobby_id"), rs.getInt("player_id")) }
                .list()
                .groupBy({ it.first }, { it.second })
        return handle
            .createQuery(
                """
                SELECT l.*, u.* FROM dbo.lobbies l
                JOIN dbo.users u ON l.owner_id = u.id
                """.trimIndent(),
            )
            .map { rs, _ ->
                Lobby(
                    id = rs.getInt("id"),
                    name = Name(rs.getString("name")),
                    description = Description(rs.getString("description")),
                    owner =
                        User(
                            id = rs.getInt("owner_id"),
                            name = Name(rs.getString("u.name")),
                            email = Email(rs.getString("u.email")),
                            passwordValidationInfo = PasswordValidationInfo(rs.getString("u.password_validation")),
                        ),
                    expectedUsers = rs.getInt("n_of_users"),
                    rounds = rs.getInt("rounds"),
                    timePerRound = rs.getInt("time_per_round"),
                    createdAt = rs.getTimestamp("created_at").toInstant(),
                    players =
                        lobbyPlayers.map { playerId ->
                            handle
                                .createQuery("SELECT * FROM dbo.users WHERE id = :id")
                                .bind("id", playerId)
                                .map { userRs, _ ->
                                    User(
                                        id = userRs.getInt("id"),
                                        name = Name(userRs.getString("name")),
                                        email = Email(userRs.getString("email")),
                                        passwordValidationInfo = PasswordValidationInfo(userRs.getString("password_validation")),
                                    )
                                }
                                .findOne()
                                .orElseThrow { IllegalStateException("Player with id $playerId not found") }
                        },
                )
            }
            .list()
    }

    override fun update(entity: Lobby) {
        handle
            .createUpdate(
                """
                UPDATE dbo.lobbies 
                SET name = :name, description = :description, owner_id = :owner_id, expected_users = :expected_users, rounds = :rounds, time_per_round = :time_per_round
                WHERE id = :id
                """.trimIndent(),
            )
            .bind("id", entity.id)
            .bind("name", entity.name)
            .bind("description", entity.description)
            .bind("owner_id", entity.owner.id)
            .bind("expected_users", entity.expectedUsers)
            .bind("rounds", entity.rounds)
            .bind("time_per_round", entity.timePerRound)
            .execute()
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.lobbies").execute()
    }
}
