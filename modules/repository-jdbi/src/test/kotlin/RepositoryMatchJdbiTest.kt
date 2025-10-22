package chepd.repositoryJdbi

import chepd.domain.pt.isel.chepd.domain.*
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.TransactionManagerJdbi
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.utils.Environment
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.postgresql.ds.PGSimpleDataSource
import java.time.Instant
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals

class RepositoryMatchJdbiTest {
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
            repoUsers.createUser(Name("Ana Teste Silva"), Email("ana@isel.pt" ), PasswordValidationInfo("ana67"))
            repoLobbies.createLobby(Name("Test Lobby 1"), Description("A lobby for testing 1"), marco,2,3, 60, Instant.now())
        }
    }

    @Test
    fun `createMatch and findById`() {
        trxManager.run {
            val lobby = repoLobbies.findAll().first()
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            val found = repoMatches.findById(match.id)!!
            assertEquals(match.copy(createdAt = found.createdAt), found)
        }
    }

    @Test
    fun `findById returns null for non-existent match`() {
        trxManager.run {
            val found = repoMatches.findById(999999)
            assertEquals(null, found)
        }
    }

    @Test
    fun `updateMatch modifies existing match`() {
        trxManager.run {
            val lobby = repoLobbies.findAll().first()
            val match = repoMatches.createMatch(lobby, Status.PARTICIPATION, 1, LocalDateTime.now())
            val updatedMatch = match.copy(status = Status.FINISHED, currentRound = match.currentRound + 1)
            repoMatches.updateMatch(updatedMatch)
            val found = repoMatches.findById(match.id)
            assertEquals(updatedMatch, found)
        }
    }

    @Test
    fun `deleteById removes the match`() {
        trxManager.run {
            val lobby = repoLobbies.findAll().first()
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            repoMatches.deleteById(match.id)
            val found = repoMatches.findById(match.id)
            assertEquals(null, found)
        }
    }


    @Test
    fun `findAll returns matches created for specific lobbies`() {
        trxManager.run {
            val ownerMarco = repoUsers.findByEmail("marco@gmail.com")!!
            val ownerAna = repoUsers.findByEmail("ana@isel.pt")!!
            val lobby1 = repoLobbies.createLobby(Name("Lobby A"), Description("First"), ownerMarco, 4, 3, 60, Instant.now())
            val lobby2 = repoLobbies.createLobby(Name("Lobby B"), Description("Second"), ownerAna, 3, 2, 45, Instant.now())
            val match1 = repoMatches.createMatch(lobby1, Status.ACTIVE, 1, LocalDateTime.now())
            val match2 = repoMatches.createMatch(lobby2, Status.ACTIVE, 1, LocalDateTime.now())
            val matches = repoMatches.findAll()
            val createdCount = matches.count { it.id == match1.id || it.id == match2.id }
            assertEquals(2, createdCount)
        }
    }

    @Test
    fun `addRoundPlayer adds a player to the match roundPlayers`() {
        trxManager.run {
            val lobby = repoLobbies.findAll().first()
            val match = repoMatches.createMatch(lobby, Status.ACTIVE, 1, LocalDateTime.now())
            val user = repoUsers.findByEmail("ana@isel.pt")!!
            val updatedMatch = repoMatches.addRoundPlayer(match.id, user)
            assertEquals(true, updatedMatch!!.roundPlayers.contains(user))
        }
    }

}