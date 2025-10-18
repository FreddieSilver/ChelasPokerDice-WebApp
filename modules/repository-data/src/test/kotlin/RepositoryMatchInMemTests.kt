package chepd.repositoryMem

import chepd.domain.Description
import chepd.domain.Email
import chepd.domain.Name
import chepd.domain.PasswordValidationInfo
import chepd.domain.Status
import chepd.domain.User
import org.junit.jupiter.api.Assertions.assertNull
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RepositoryMatchInMemTests {
    @Test
    fun createMatch_assignsSequentialIdsAndAddsToRepository() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        val m1 = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())
        val m2 = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        assertEquals(1, m1.id)
        assertEquals(2, m2.id)
        assertEquals(2, repo.findAll().size)
    }

    @Test
    fun findById_returnsCorrectMatchAndNullForMissing() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        val m = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val found = repo.findById(m.id)
        assertEquals(m, found)

        val notFound = repo.findById(9999)
        assertNull(notFound)
    }

    @Test
    fun findByLobbyId_returnsMatchForLobbyOrNull() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("MyLobby"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        val match = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val found = repo.findByLobbyId(lobby.id)
        assertTrue(found != null)
        assertEquals(match.id, found?.id)

        val none = repo.findByLobbyId(9999)
        assertNull(none)
    }

    @Test
    fun updateMatch_replacesExistingMatch() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        val match = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val updated = match.copy(currentRound = 5)
        repo.updateMatch(updated)

        val found = repo.findById(match.id)
        assertEquals(5, found?.currentRound)
    }

    @Test
    fun deleteById_removesMatch() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        val match = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        repo.deleteById(match.id)
        val found = repo.findById(match.id)
        assertNull(found)
        assertTrue(repo.findAll().isEmpty())
    }

    @Test
    fun clear_resetsStorageAndNextId() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val repo = RepositoryMatchInMem()
        repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())
        repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        repo.clear()
        assertTrue(repo.findAll().isEmpty())

        val m = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())
        assertEquals(1, m.id)
    }

    @Test
    fun addRoundPlayer_returnsNullWhenUserOrMatchNotFound() {
        val repo = RepositoryMatchInMem()
        val resultForMissingMatch = repo.addRoundPlayer(9999, 1)
        assertNull(resultForMissingMatch)

        // Attempt to add to an existing match but with non-existent user id
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val match = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val resultForMissingUser = repo.addRoundPlayer(match.id, 9999)
        assertNull(resultForMissingUser)
    }

    @Test
    fun addRoundPlayer_addsPlayerToMatchRound() {
        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val repo = RepositoryMatchInMem()
        val match = repo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())
        val addedPlayer = repo.addRoundPlayer(match.id, user.id)
        assertTrue(addedPlayer != null)
        assertEquals(user.id, addedPlayer?.id)
    }
}
