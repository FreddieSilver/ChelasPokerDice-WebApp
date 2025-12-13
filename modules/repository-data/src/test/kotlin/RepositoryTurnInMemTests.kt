package chepd.repositoryMem

import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.Status
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.domain.User
import pt.isel.chepd.mem.RepositoryDiceRollInMem
import pt.isel.chepd.mem.RepositoryLobbyInMem
import pt.isel.chepd.mem.RepositoryMatchInMem
import pt.isel.chepd.mem.RepositoryRoundInMem
import pt.isel.chepd.mem.RepositoryTurnInMem
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryTurnInMemTests {
    @Test
    fun createTurn_addsTurnAndCanBeRetrievedByRoundAndTurnNumber() {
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

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))

        val repo = RepositoryTurnInMem()
        val turn = repo.createTurn(round, owner, 1)

        val found = repo.findByRound(round, 1)
        assertNotNull(found)
        assertEquals(turn, found)
        val all = repo.findAllByRound(round)
        assertEquals(1, all.size)
        assertTrue(all.contains(turn))
    }

    @Test
    fun findByRound_returnsNullWhenTurnDoesNotExist() {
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

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))

        val repo = RepositoryTurnInMem()
        val found = repo.findByRound(round, 99)
        assertNull(found)
    }

    @Test
    fun findAllByRound_returnsEmptyListWhenNoTurns() {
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

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))

        val repo = RepositoryTurnInMem()
        val all = repo.findAllByRound(round)
        assertTrue(all.isEmpty())
    }

    @Test
    fun updateTurn_replacesExistingTurnPlayer() {
        val owner1 = User(1, Name("owner1"), Email("o1@gmail.com"), PasswordValidationInfo("pw"))
        val owner2 = User(2, Name("owner2"), Email("o2@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby =
            lobbyRepo.createLobby(
                Name("L1"),
                Description("desc"),
                owner1,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner1), listOf(owner1, owner2))

        val repo = RepositoryTurnInMem()
        repo.createTurn(round, owner1, 1)

        val updated =
            repo.updateTurn(
                Turn(
                    id = 1,
                    round = round,
                    player = owner2,
                    turnNumber = 1,
                ),
            )

        val found = repo.findByRound(round, 1)
        assertNotNull(found)
        assertEquals(owner2.id, found.player.id)
        assertEquals(updated, found)
    }

    @Test
    fun findCurrentDiceRoll_returnsNullWhenNoDiceRollPresent() {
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

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner), listOf(owner))

        val repo = RepositoryTurnInMem()
        val turn = repo.createTurn(round, owner, 1)

        val diceRepo = RepositoryDiceRollInMem()
        val dice = diceRepo.findByTurn(turn)
        assertNull(dice)
    }
}
