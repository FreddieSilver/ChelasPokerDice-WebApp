package chepd.repositoryMem

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import chepd.domain.pt.isel.chepd.domain.Turn
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryLobbyInMem
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryMatchInMem
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryRoundInMem
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryTurnInMem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import java.time.LocalDateTime

class RepositoryTurnInMemTests {

    @Test
    fun createTurn_addsTurnAndCanBeRetrievedByRoundAndTurnNumber() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby = lobbyRepo.createLobby(
            Name("L1"),
            Description("desc"),
            owner,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC)
        )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner))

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
        val lobby = lobbyRepo.createLobby(
            Name("L1"),
            Description("desc"),
            owner,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC)
        )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner))

        val repo = RepositoryTurnInMem()
        val found = repo.findByRound(round, 99)
        assertNull(found)
    }

    @Test
    fun findAllByRound_returnsEmptyListWhenNoTurns() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby = lobbyRepo.createLobby(
            Name("L1"),
            Description("desc"),
            owner,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC)
        )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner))

        val repo = RepositoryTurnInMem()
        val all = repo.findAllByRound(round)
        assertTrue(all.isEmpty())
    }

    @Test
    fun updateTurn_replacesExistingTurnPlayer() {
        val owner1 = User(1, Name("owner1"), Email("o1@gmail.com"), PasswordValidationInfo("pw"))
        val owner2 = User(2, Name("owner2"), Email("o2@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby = lobbyRepo.createLobby(
            Name("L1"),
            Description("desc"),
            owner1,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC)
        )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner1))

        val repo = RepositoryTurnInMem()
        repo.createTurn(round, owner1, 1)

        val updated = repo.updateTurn(
            Turn(
                round = round,
                player = owner2,
                turnNumber = 1
            )
        )

        val found = repo.findByRound(round, 1)
        assertNotNull(found)
        assertEquals(owner2.id, found?.player?.id)
        assertEquals(updated, found)
    }

    @Test
    fun findCurrentDiceRoll_returnsNullWhenNoDiceRollPresent() {
        val owner = User(1, Name("owner"), Email("owner@gmail.com"), PasswordValidationInfo("pw"))
        val lobbyRepo = RepositoryLobbyInMem()
        val lobby = lobbyRepo.createLobby(
            Name("L1"),
            Description("desc"),
            owner,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC)
        )
        val matchRepo = RepositoryMatchInMem()
        val match = matchRepo.createMatch(lobby, Status.ACTIVE, 0, LocalDateTime.now())

        val roundRepo = RepositoryRoundInMem()
        val round = roundRepo.createRound(match, 1, 0, 50, listOf(owner))

        val repo = RepositoryTurnInMem()
        val turn = repo.createTurn(round, owner, 1)

        val dice = repo.findCurrentDiceRoll(turn)
        assertNull(dice)
    }
}
