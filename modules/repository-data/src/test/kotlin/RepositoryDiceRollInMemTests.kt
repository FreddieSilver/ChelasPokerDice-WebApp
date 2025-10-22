package chepd.repositoryMem

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.DiceFace
import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import chepd.repositoryMem.pt.isel.chepd.mem.*
import pt.isel.chepd.mem.RepositoryMatchInMem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import java.time.LocalDateTime

class RepositoryDiceRollInMemTests {

    @Test
    fun createDiceRoll_addsDiceRollAndCanBeRetrievedByTurn() {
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

        val turnRepo = RepositoryTurnInMem()
        val turn = turnRepo.createTurn(round, owner, 1)

        val repo = RepositoryDiceRollInMem()
        val faces = listOf(DiceFace.JACK, DiceFace.QUEEN)
        val diceRoll = repo.createDiceRoll(turn, 1, faces)

        val found = repo.findByTurn(turn)
        assertNotNull(found)
        assertEquals(diceRoll, found)
        assertEquals(2, found?.faces?.size)
        assertTrue(found?.faces?.contains(DiceFace.JACK) == true)
    }

    @Test
    fun updateDiceRoll_replacesFacesForGivenTurnAndRollNumber() {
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

        val turnRepo = RepositoryTurnInMem()
        val turn = turnRepo.createTurn(round, owner, 1)

        val repo = RepositoryDiceRollInMem()
        repo.createDiceRoll(turn, 1, listOf(DiceFace.JACK))

        val updated = repo.updateDiceRoll(turn, 1, listOf(DiceFace.JACK, DiceFace.JACK))

        val found = repo.findByTurn(turn)
        assertNotNull(found)
        assertEquals(updated.faces, found?.faces)
        assertEquals(2, found?.faces?.size)
    }

    @Test
    fun updateDiceRoll_throwsWhenDiceRollNotFound() {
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

        val turnRepo = RepositoryTurnInMem()
        val turn = turnRepo.createTurn(round, owner, 1)

        val repo = RepositoryDiceRollInMem()

        assertFailsWith<IllegalArgumentException> {
            repo.updateDiceRoll(turn, 1, listOf(DiceFace.JACK))
        }
    }

    @Test
    fun findByTurn_returnsNullWhenNoDiceRollPresent() {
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

        val turnRepo = RepositoryTurnInMem()
        val turn = turnRepo.createTurn(round, owner, 1)

        val repo = RepositoryDiceRollInMem()
        val found = repo.findByTurn(turn)
        assertNull(found)
    }
}
