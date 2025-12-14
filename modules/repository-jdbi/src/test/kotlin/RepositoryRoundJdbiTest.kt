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

class RepositoryRoundJdbiTest {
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
            val lobby =
                repoLobbies.createLobby(
                    Name("Test Lobby 1"),
                    Description("A lobby for testing 1"),
                    marco,
                    2,
                    3,
                    10,
                    Instant.now(),
                )
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
        }
    }

    @Test
    fun `createRound inserts a new round and returns it`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val winner = listOf(repoUsers.findByEmail("ana@isel.pt")!!)
            val createdRound = repoRounds.createRound(match, 1, 1, 100, winner, winner)
            val foundRound = repoRounds.findByMatch(match.id, 1)!!
            assertEquals(createdRound.copy(currentTurn = foundRound.currentTurn), foundRound)
        }
    }

    @Test
    fun `findByMatch returns null for non-existent round`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findByMatch(match.id, 9999) // Assuming round number 9999 does not exist
            assertEquals(null, round)
        }
    }

    @Test
    fun `findAllByMatch returns all rounds for a match`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val winner = listOf(repoUsers.findByEmail("ana@isel.pt")!!)
            repoRounds.createRound(match, 1, 1, 100, winner, winner)
            repoRounds.createRound(match, 2, 1, 200, winner, winner)
            val rounds = repoRounds.findAllByMatch(match.id)
            assertEquals(2, rounds.size)
        }
    }

    @Test
    fun `updateRound modifies an existing round`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val winner = listOf(repoUsers.findByEmail("ana@isel.pt")!!)
            val round = repoRounds.createRound(match, 1, 1, 100, winner, winner)
            val updatedRound = round.copy(totalAnte = 150)
            repoRounds.updateRound(updatedRound)
            val foundRound = repoRounds.findByMatch(match.id, 1)!!
            assertEquals(updatedRound.copy(currentTurn = foundRound.currentTurn), foundRound)
        }
    }

    @Test
    fun `findById returns the correct round`() {
        trxManager.run {
            val match = repoMatches.findAll().first()
            val winner = listOf(repoUsers.findByEmail("ana@isel.pt")!!)
            val createdRound = repoRounds.createRound(match, 1, 1, 100, winner, winner)
            val foundRound = repoRounds.findById(createdRound.id)!!
            val expected = createdRound.copy(currentTurn = foundRound.currentTurn)
            assertEquals(expected, foundRound)
        }
    }
}
