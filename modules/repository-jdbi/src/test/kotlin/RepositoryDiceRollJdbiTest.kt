package chepd.repositoryJdbi

import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.postgresql.ds.PGSimpleDataSource
import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.Status
import pt.isel.chepd.jdbi.TransactionManagerJdbi
import pt.isel.chepd.jdbi.utils.Environment
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
import java.time.Instant
import java.time.LocalDateTime

class RepositoryDiceRollJdbiTest {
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
        RepositoryTurnJdbiTest.trxManager.run {
            repoUsers.clear()
            repoLobbies.clear()
            val marco = repoUsers.createUser(Name("Marco Teste Marques"), Email("marco@gmail.com"), PasswordValidationInfo("qwerty"))
            val ana = repoUsers.createUser(Name("Ana Teste Silva"), Email("ana@isel.pt"), PasswordValidationInfo("ana67"))
            val lobby = repoLobbies.createLobby(Name("Test Lobby 1"), Description("A lobby for testing 1"), marco, 2, 3, 60, Instant.now())
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            val round = repoRounds.createRound(match, 1, 1, 120, listOf(), listOf(marco, ana))
            repoTurns.createTurn(round, marco, 1)
        }
    }

    @Test
    fun `createDiceRoll and findByTurn`() {
        RepositoryTurnJdbiTest.trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val turn = repoTurns.findAllByRound(round)!!.first()
            val diceRoll = repoDiceRolls.createDiceRoll(turn, 2, listOf(DiceFace.ACE, DiceFace.KING, DiceFace.TEN))
            val found = repoDiceRolls.findByTurn(turn)
            assertEquals(diceRoll, found)
        }
    }

    @Test
    fun `findByTurn returns null for non-existent turn`() {
        RepositoryTurnJdbiTest.trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val turn = repoTurns.findAllByRound(round)!!.first()
            val found = repoDiceRolls.findByTurn(turn.copy(turnNumber = 9999))
            assertEquals(null, found)
        }
    }

    @Test
    fun `updateDiceRoll modifies existing dice roll`() {
        RepositoryTurnJdbiTest.trxManager.run {
            val match = repoMatches.findAll().first()
            val round = repoRounds.findAllByMatch(match.id).first()
            val turn = repoTurns.findAllByRound(round)!!.first()
            val diceRoll = repoDiceRolls.createDiceRoll(turn, 2, listOf(DiceFace.ACE, DiceFace.KING, DiceFace.TEN))
            val updatedDiceRoll = diceRoll.copy(rollNumber = 3, faces = listOf(DiceFace.QUEEN, DiceFace.JACK))
            repoDiceRolls.updateDiceRoll(
                updatedDiceRoll,
            )

            val found = repoDiceRolls.findByTurn(turn)
            assertEquals(updatedDiceRoll, found)
        }
    }
}
