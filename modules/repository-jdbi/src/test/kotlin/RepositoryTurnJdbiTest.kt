package chepd.repositoryJdbi

import chepd.domain.*
import chepd.repositoryJdbi.utils.Environment
import chepd.repositoryJdbi.utils.configureWithAppRequirements
import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.postgresql.ds.PGSimpleDataSource
import java.time.Instant
import java.time.LocalDateTime
import kotlin.test.Test

class RepositoryTurnJdbiTest {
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
            val marco = repoUsers.createUser(Name("Marco Teste Marques"), Email("marco@gmail.com"), PasswordValidationInfo("qwerty"))
            val ana = repoUsers.createUser(Name("Ana Teste Silva"), Email("ana@isel.pt" ), PasswordValidationInfo("ana67"))
            val lobby = repoLobbies.createLobby(Name("Test Lobby 1"), Description("A lobby for testing 1"), marco,2,3, 60, Instant.now())
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            repoMatches.addRoundPlayer(match.id,ana)

        }
    }




}