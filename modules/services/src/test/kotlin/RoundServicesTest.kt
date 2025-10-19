package chepd.services

import chepd.services.round.RoundError
import chepd.services.round.RoundServices
import chepd.services.match.MatchServices
import chepd.services.lobby.LobbyServices
import chepd.services.user.UserServices
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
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
    fun `startRound starts round when lobby is full and owner authorized`() {
        val owner =
            userService.createUser("Alice", "alice@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Bob", "bob@isel.pt", "Secret_123").let {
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
            matchService.startMatch(lobby.id).let {
                check(it is Success)
                it.value
            }

        val startedRound =
            roundService.startRound(match.id, 1, owner.id).let {
                check(it is Success)
                it.value
            }

        // verifica que a ronda foi criada/iniciada (propriedades mínimas)
        assertNotNull(startedRound)
        assertTrue(startedRound.currentTurn >= 1)
    }

    @Test
    fun `payAnte deducts ante and increases round pot for player in match`() {
        val owner =
            userService.createUser("Carol", "carol@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Dave", "dave@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }

        val otherPlayer=
            userService.createUser("Eve","eve@isel.pt","Password_123").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("AnteRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        lobbyService.joinLobby(lobby.id, other.id).let { check(it is Success) }
        lobbyService.joinLobby(lobby.id, otherPlayer.id).let { check(it is Success) }

        val match =
            matchService.startMatch(lobby.id).let {
                check(it is Success)
                it.value
            }

        roundService.startRound(match.id, 1, owner.id).let { check(it is Success) }

        val paid =
            roundService.payAnte(match.id, 1, other.id).let {
                check(it is Success)
                it.value
            }

        assertEquals(RoundServices.MINIMUM_ANTE_AMOUNT, paid.totalAnte)
    }

    @Test
    fun `payAnte returns PlayerNotInMatch for user not in match`() {
        val owner =
            userService.createUser("Eve", "eve@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Frank", "frank@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }
        val outsider =
            userService.createUser("Gina", "gina@isel.pt", "Password_123").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("NoJoinRoom", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        // only other joins
        lobbyService.joinLobby(lobby.id, other.id).let { check(it is Success) }

        val match =
            matchService.startMatch(lobby.id).let {
                check(it is Success)
                it.value
            }

        roundService.startRound(match.id, 1, owner.id).let { check(it is Success) }

        roundService.payAnte(match.id, 1, outsider.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<RoundError.PlayerNotInMatch>(it.value)
        }
    }

    @Test
    fun `endRound returns RoundNotFound for invalid match or round id`() {
        roundService.endRound(999999, 1).also {
            assertIs<Either.Left<*>>(it)
            assertIs<RoundError.RoundNotFound>(it.value)
        }
    }
}
