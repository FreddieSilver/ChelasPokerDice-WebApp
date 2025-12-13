package chepd.repositoryJdbi

import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.postgresql.ds.PGSimpleDataSource
import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Lobby
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.jdbi.TransactionManagerJdbi
import pt.isel.chepd.jdbi.utils.Environment
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
import java.time.Instant
import kotlin.test.assertEquals

class RepositoryLobbyJdbiTest {
    companion object {
        private val jdbi =
            Jdbi
                .create(
                    PGSimpleDataSource().apply {
                        val url = Environment.getDbUrl()
                        setURL(url)
                    },
                ).configureWithAppRequirements()
        val trxManager = TransactionManagerJdbi(jdbi)
    }

    @BeforeEach
    fun setup() {
        trxManager.run {
            repoUsers.clear()
            repoLobbies.clear()
            repoUsers.createUser(Name("Marco Teste Marques"), Email("marco@gmail.com"), PasswordValidationInfo("qwerty"))
            repoUsers.createUser(Name("Ana Teste Silva"), Email("ana@isel.pt"), PasswordValidationInfo("ana67"))
        }
    }

    @Test
    fun `createLobby and findById`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val lobby = repoLobbies.createLobby(Name("Test Lobby"), Description("A lobby for testing"), marco!!, 4, 5, 60, Instant.now())
            val found = repoLobbies.findById(lobby.id)
            assertEquals(lobby, found)
        }
    }

    @Test
    fun `deleteLobby and check it's gone`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val lobby =
                repoLobbies.createLobby(
                    Name("Test Lobby"),
                    Description("A lobby for testing"),
                    marco!!,
                    4,
                    5,
                    60,
                    Instant.now(),
                )
            repoLobbies.deleteById(lobby.id)
            val found = repoLobbies.findById(lobby.id)
            assertEquals(null, found)
        }
    }

    @Test
    fun `findAll returns list containing created lobbies`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val ana = repoUsers.findByEmail("ana@isel.pt")
            val lobby1 = repoLobbies.createLobby(Name("Lobby One"), Description("First lobby"), marco!!, 4, 5, 60, Instant.now())
            val lobby2 = repoLobbies.createLobby(Name("Lobby Two"), Description("Second lobby"), ana!!, 3, 4, 45, Instant.now())
            val lobbies = repoLobbies.findAll()
            assertEquals(2, lobbies.size)
            assert(lobbies.contains(lobby1))
            assert(lobbies.contains(lobby2))
        }
    }

    @Test
    fun `createLobby adds owner as player`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val lobby1 = repoLobbies.createLobby(Name("Lobby One"), Description("First lobby"), marco!!, 4, 5, 60, Instant.now())
            assert(lobby1.players.size == 1)
            assert(lobby1.players.contains(marco))
            assert(lobby1.owner == marco)
        }
    }

    @Test
    fun `findById returns null for non-existent lobby`() {
        trxManager.run {
            val found = repoLobbies.findById(9999) // Assuming 9999 does not exist
            assertEquals(null, found)
        }
    }

    @Test
    fun `findAll returns empty list when no lobbies exist`() {
        trxManager.run {
            repoLobbies.clear()
            val lobbies = repoLobbies.findAll()
            assertEquals(0, lobbies.size)
        }
    }

    @Test
    fun `deleteById does not throw when deleting non-existent lobby`() {
        trxManager.run {
            kotlin.runCatching {
                repoLobbies.deleteById(9999) // Assuming 9999 does not exist
            }.onFailure {
                assert(false) { "Exception should not be thrown" }
            }
        }
    }

    @Test
    fun `update modifies existing lobby`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val ana = repoUsers.findByEmail("ana@isel.pt")
            val lobby =
                repoLobbies.createLobby(
                    Name("Initial Lobby"),
                    Description("Initial description"),
                    marco!!,
                    4,
                    5,
                    60,
                    Instant.now(),
                )
            val updatedLobby =
                lobby.copy(
                    name = Name("Updated Lobby"),
                    description = Description("Updated description"),
                    players = listOf(marco, ana!!),
                    expectedUsers = 6,
                    rounds = 7,
                    timePerRound = 90,
                )
            repoLobbies.update(updatedLobby)
            val found = repoLobbies.findById(lobby.id)
            assertEquals(updatedLobby, found)
            // check players table was updated too
            assertEquals(2, found!!.players.size)
            assert(found.players.contains(marco))
            assert(found.players.contains(ana))
        }
    }

    @Test
    fun `update does not modify non-existent lobby`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val nonExistentLobby =
                Lobby(
                    id = 9999,
                    name = Name("Non-existent Lobby"),
                    description = Description("This lobby does not exist"),
                    owner = marco!!,
                    players = listOf(marco),
                    expectedUsers = 4,
                    rounds = 5,
                    timePerRound = 60,
                    createdAt = Instant.now(),
                )
            kotlin.runCatching {
                repoLobbies.update(nonExistentLobby)
            }.onFailure {
                assert(false) { "Exception should not be thrown when updating non-existent lobby" }
            }
            val found = repoLobbies.findById(nonExistentLobby.id)
            assertEquals(null, found)
        }
    }

    @Test
    fun `clear removes all lobbies and players`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val ana = repoUsers.findByEmail("ana@isel.pt")
            repoLobbies.createLobby(Name("Lobby One"), Description("First lobby"), marco!!, 4, 5, 60, Instant.now())
            repoLobbies.createLobby(Name("Lobby Two"), Description("Second lobby"), ana!!, 3, 4, 45, Instant.now())
            repoLobbies.clear()
            val lobbies = repoLobbies.findAll()
            assertEquals(0, lobbies.size)
        }
    }
}
