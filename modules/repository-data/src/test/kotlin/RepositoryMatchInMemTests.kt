package chepd.repositoryMem

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryLobbyInMem
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryMatchInMem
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

        val user = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val resultForMissingMatch = repo.addRoundPlayer(9999, user)
        assertNull(resultForMissingMatch)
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
        val addedPlayer = repo.addRoundPlayer(match.id, user)
        assertTrue(addedPlayer != null)
        assertEquals(user.id, addedPlayer?.id)
    }
}
