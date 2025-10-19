package chepd.repositoryJdbi

import chepd.domain.Description
import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.repositoryJdbi.RepositoryUserJdbiTest.Companion
import chepd.repositoryJdbi.utils.Environment
import chepd.repositoryJdbi.utils.configureWithAppRequirements
import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.postgresql.ds.PGSimpleDataSource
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
        RepositoryUserJdbiTest.trxManager.run {
            repoUsers.clear()
            repoLobbies.clear()
            repoUsers.createUser(Name("Marco Teste Marques"), Email("marco@gmail.com"), PasswordValidationInfo("qwerty"))
        }
    }

    @Test
    fun `createLobby and findById`() {
        trxManager.run {
            val marco = repoUsers.findByEmail("marco@gmail.com")
            val lobby = repoLobbies.createLobby(Name("Test Lobby"), Description("A lobby for testing"),marco!!, 4,5,60, Instant.now())
            val found = repoLobbies.findById(lobby.id)
            assertEquals(lobby, found)
        }
    }

    @Test
    fun `deleteLobby and check it's gone`() {
        trxManager.run {

            }
        }
}