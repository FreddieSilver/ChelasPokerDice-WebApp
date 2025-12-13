package chepd.repositoryJdbi

import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.postgresql.ds.PGSimpleDataSource
import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.Status
import pt.isel.chepd.jdbi.TransactionManagerJdbi
import pt.isel.chepd.jdbi.utils.Environment
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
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
        trxManager.run {
            repoUsers.clear()
            repoLobbies.clear()
            val marco = repoUsers.createUser(Name("Marco Teste Marques"), Email("marco@gmail.com"), PasswordValidationInfo("qwerty"))
            val ana = repoUsers.createUser(Name("Ana Teste Silva"), Email("ana@isel.pt"), PasswordValidationInfo("ana67"))
            val lobby = repoLobbies.createLobby(Name("Test Lobby 1"), Description("A lobby for testing 1"), marco, 2, 3, 60, Instant.now())
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            repoRounds.createRound(match, 1, 1, 120, listOf(), listOf(marco, ana))
        }
    }

    @Test
    fun `createTurn inserts a new turn and returns it`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val marco = repoUsers.findByEmail("marco@gmail.com")!!
            val createdTurn = repoTurns.createTurn(round, marco, 1)
            val foundTurn = repoTurns.findByRound(round, 1)!!
            assertEquals(createdTurn, foundTurn)
        }
    }

    @Test
    fun `findByRound returns null for non-existent turn`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val turn = repoTurns.findByRound(round, 9999) // Assuming turn number 9999 does not exist
            assertEquals(null, turn)
        }
    }

    @Test
    fun `findAllByRound returns all turns for a round`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val marco = repoUsers.findByEmail("marco@gmail.com")!!
            val ana = repoUsers.findByEmail("ana@isel.pt")!!
            repoTurns.createTurn(round, marco, 1)
            repoTurns.createTurn(round, ana, 2)
            val turns = repoTurns.findAllByRound(round)!!
            assertEquals(2, turns.size)
        }
    }

    @Test
    fun `updateTurn modifies an existing turn`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val marco = repoUsers.findByEmail("marco@gmail.com")!!
            val turn = repoTurns.createTurn(round, marco, 1)
            val updatedTurn = turn.copy(turnNumber = 2)
            repoTurns.updateTurn(updatedTurn)
            val foundTurn = repoTurns.findByRound(round, 2)!!
            assertEquals(updatedTurn, foundTurn)
        }
    }
}
