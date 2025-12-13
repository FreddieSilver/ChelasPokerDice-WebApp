package chepd.services

import pt.isel.chepd.services.match.MatchServices
import pt.isel.chepd.services.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.services.lobby.LobbyServices
import pt.isel.chepd.services.round.RoundServices
import pt.isel.chepd.services.round.RoundError
import pt.isel.chepd.services.user.UserServices
import kotlin.test.*

@SpringJUnitConfig(TestConfiguration::class, RoundServices::class, MatchServices::class, LobbyServices::class, UserServices::class)
class RoundServicesTest {

    @Autowired
    private lateinit var roundService: RoundServices

    @Autowired
    private lateinit var matchService: MatchServices

    @Autowired
    private lateinit var lobbyService: LobbyServices

    @Autowired
    private lateinit var userService: UserServices

    @Test
    fun `startRound starts round `() {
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
            lobbyService.createLobby("RoundRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        lobbyService.joinLobby(lobby.id, other.id).let { check(it is Success) }

        val match =
            matchService.startMatch(lobby.id, owner.id).let {
                check(it is Success)
                it.value
            }

        val startedRound =
            roundService.startRound(match.id, 1, owner.id).let {
                println(it)
                check(it is Success)
                it.value
            }

        // verifica que a ronda foi criada/iniciada (propriedades mínimas)
        assertNotNull(startedRound)
        assertTrue(startedRound.currentTurn >= 1)
        assertEquals(2, startedRound.roundPlayers.size)
    }

    @Test
    fun `startRound returns MatchNotFound for invalid match id`() {
        roundService.startRound(999999, 1, 1).also {
            assertIs<Either.Left<*>>(it)
            assertIs<RoundError.RoundNotFound>(it.value)
        }
    }


    @Test
    fun `endRound returns RoundNotFound for invalid match or round id`() {
        val owner =
            userService.createUser("Alice", "Alice@tester.com", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val lobby =
            lobbyService.createLobby("EndRoundRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }
        roundService.endRound(999999, 1,lobby.owner.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<RoundError.RoundNotFound>(it.value)
        }
    }
}
