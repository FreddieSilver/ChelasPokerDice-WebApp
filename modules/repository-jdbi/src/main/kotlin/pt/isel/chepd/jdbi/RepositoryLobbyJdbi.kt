package pt.isel.chepd.jdbi

import org.jdbi.v3.core.Handle
import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Lobby
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.User
import pt.isel.chepd.jdbi.mapper.LobbyMapper
import pt.isel.chepd.repository.LobbyRepository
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
                .bind("name", name.name)
                .bind("description", description.description)
                .bind("owner_id", owner.id)
                .bind("expected_users", expectedUsers)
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

        return handle
            .createQuery("SELECT l.* FROM dbo.lobbies l WHERE l.id = :id")
            .bind("id", id)
            .map(LobbyMapper(handle))
            .findOne()
            .orElseThrow { IllegalStateException("Created lobby with id $id not found") }
    }

    override fun deleteById(id: Int) {
        handle
            .createUpdate("DELETE FROM dbo.lobby_players WHERE lobby_id = :id")
            .bind("id", id)
            .execute()

        handle
            .createUpdate("DELETE FROM dbo.lobbies WHERE id = :id")
            .bind("id", id)
            .execute()
    }

    override fun findById(id: Int): Lobby? {
        return handle
            .createQuery("SELECT l.* FROM dbo.lobbies l WHERE l.id = :id")
            .bind("id", id)
            .map(LobbyMapper(handle))
            .findOne()
            .orElse(null)
    }

    override fun findAll(): List<Lobby> {
        return handle
            .createQuery("SELECT l.* FROM dbo.lobbies l")
            .map(LobbyMapper(handle))
            .list()
    }

    override fun update(entity: Lobby) {
        val updatedRows =
            handle
                .createUpdate(
                    """
                    UPDATE dbo.lobbies
                    SET name = :name,
                        description = :description,
                        owner_id = :owner_id,
                        expected_users = :expected_users,
                        rounds = :rounds,
                        time_per_round = :time_per_round,
                        created_at = :created_at
                    WHERE id = :id
                    """.trimIndent(),
                )
                .bind("name", entity.name.name)
                .bind("description", entity.description.description)
                .bind("owner_id", entity.owner.id)
                .bind("expected_users", entity.expectedUsers)
                .bind("rounds", entity.rounds)
                .bind("time_per_round", entity.timePerRound)
                .bind("created_at", entity.createdAt)
                .bind("id", entity.id)
                .execute()

        if (updatedRows == 0) return

        handle
            .createUpdate(
                """
                DELETE FROM dbo.lobby_players
                WHERE lobby_id = :lobbyId
                """.trimIndent(),
            )
            .bind("lobbyId", entity.id)
            .execute()

        val insert =
            handle.createUpdate(
                """
                INSERT INTO dbo.lobby_players (lobby_id, player_id)
                VALUES (:lobby_id, :player_id)
                """.trimIndent(),
            )

        entity.players.forEach { player ->
            insert
                .bind("lobby_id", entity.id)
                .bind("player_id", player.id)
                .execute()
        }
    }

    override fun clear() {
        handle.createUpdate("DELETE FROM dbo.lobbies").execute()
        handle.createUpdate("DELETE FROM dbo.lobby_players").execute()
    }
}
