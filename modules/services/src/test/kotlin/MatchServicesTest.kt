package chepd.services

import chepd.domain.pt.isel.chepd.domain.Status
import pt.isel.chepd.services.match.MatchError
import pt.isel.chepd.services.match.MatchServices
import chepd.services.pt.isel.chepd.services.Either
import pt.isel.chepd.services.lobby.LobbyServices
import chepd.services.pt.isel.chepd.services.Success
import pt.isel.chepd.services.user.UserServices
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import kotlin.test.*

@SpringJUnitConfig(TestConfiguration::class, MatchServices::class, LobbyServices::class, UserServices::class)
class MatchServicesTest {

    @Autowired
    private lateinit var service: MatchServices

    @Autowired
    private lateinit var lobbyService: LobbyServices

    @Autowired
    private lateinit var userService: UserServices

    @Test
    fun `startMatch starts match when lobby is full`() {
        val owner =
            userService.createUser("Alice", "alice@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Bob", "bob@isel.pt", "Secret_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("MatchRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        lobbyService.joinLobby(lobby.id, other.id).let {
            check(it is Success)
        }

        val started =
            service.startMatch(lobby.id).let {
                check(it is Success)
                it.value
            }

        assertEquals(Status.PARTICIPATION, started.status)
        assertEquals(0, started.currentRound)
    }

    @Test
    fun `startMatch fails when not enough players and not timed`() {
        val owner =
            userService.createUser("Carol", "carol@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("SmallRoom", "Desc", owner.id, 3, 1, 30).let {
                check(it is Success)
                it.value
            }

        val result = service.startMatch(lobby.id)
        assertIs<Either.Left<*>>(result)
        assertIs<MatchError.NotEnoughPlayers>(result.value)
    }

    @Test
    fun `startMatch returns not found for invalid lobby id`() {
        val result = service.startMatch(999999)
        assertIs<Either.Left<*>>(result)
        assertIs<MatchError.MatchNotFound>(result.value)
    }

    @Test
    fun `endMatch returns unauthorized when match not finished`() {
        val owner =
            userService.createUser("Dave", "dave@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Eve", "eve@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("PlayRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        lobbyService.joinLobby(lobby.id, other.id).let { check(it is Success) }

        val match =
            service.startMatch(lobby.id).let {
                check(it is Success)
                it.value
            }

        val result = service.endMatch(match.id)
        assertIs<Either.Left<*>>(result)
        assertIs<MatchError.UnauthorizedAction>(result.value)
    }

    @Test
    fun `endMatch returns match not found for invalid id`() {
        val result = service.endMatch(999999)
        assertIs<Either.Left<*>>(result)
        assertIs<MatchError.MatchNotFound>(result.value)
    }
}
