package chepd.repositoryMem

import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.Status
import pt.isel.chepd.domain.User
import pt.isel.chepd.mem.RepositoryLobbyInMem
import pt.isel.chepd.mem.RepositoryRoundInMem
import pt.isel.chepd.mem.RepositoryMatchInMem
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryRoundInMemTests {
    @Test
    fun createRound_addsRoundsAndCanBeRetrievedByMatchAndRoundNumber() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                owner,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val repo = RepositoryRoundInMem()
        val round1 = repo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))
        val round2 = repo.createRound(match, 2, 0, 100, listOf(owner), listOf(owner))

        val all = repo.findAllByMatch(match.id)
        assertNotNull(all)
        assertEquals(2, all.size)
        assertTrue(all.contains(round1))
        assertTrue(all.contains(round2))

        val found1 = repo.findByMatch(match.id, 1)
        val found2 = repo.findByMatch(match.id, 2)
        assertNotNull(found1)
        assertNotNull(found2)
        assertEquals(50, found1.totalAnte)
        assertEquals(100, found2.totalAnte)
        assertEquals(listOf(owner), found1.roundPlayers)
        assertEquals(listOf(owner), found2.roundPlayers)
    }

    @Test
    fun updateRound_replacesExistingRoundValues() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                owner,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val repo = RepositoryRoundInMem()
        val round = repo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))

        val updated = round.copy(totalAnte = 999)
        repo.updateRound(updated)

        val found = repo.findByMatch(match.id, 1)
        assertNotNull(found)
        assertEquals(999, found.totalAnte)
    }

    @Test
    fun findByMatch_returnsNullWhenRoundDoesNotExist() {
        val repo = RepositoryRoundInMem()
        val result = repo.findByMatch(12345, 1)
        assertNull(result)
    }

    @Test
    fun clear_removesAllRoundsForAllMatches() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                owner,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )

        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val repo = RepositoryRoundInMem()
        repo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))
        repo.createRound(match, 2, 0, 60, listOf(owner), listOf(owner))

        repo.clear()

        val all = repo.findAllByMatch(match.id)
        assertTrue(all.isEmpty())

        val found = repo.findByMatch(match.id, 1)
        assertNull(found)
    }
}
