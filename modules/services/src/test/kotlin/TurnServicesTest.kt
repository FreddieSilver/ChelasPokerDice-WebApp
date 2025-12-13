package chepd.services

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.lobby.LobbyServices
import pt.isel.chepd.services.match.MatchServices
import pt.isel.chepd.services.round.RoundServices
import pt.isel.chepd.services.turn.TurnError
import pt.isel.chepd.services.turn.TurnServices
import pt.isel.chepd.services.user.UserServices
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringJUnitConfig(
    TestConfiguration::class,
    TurnServices::class,
    RoundServices::class,
    MatchServices::class,
    LobbyServices::class,
    UserServices::class,
)
class TurnServicesTest {
    @Autowired
    private lateinit var turnService: TurnServices

    @Autowired
    private lateinit var roundService: RoundServices

    @Autowired
    private lateinit var matchService: MatchServices

    @Autowired
    private lateinit var lobbyService: LobbyServices

    @Autowired
    private lateinit var userService: UserServices

    @Test
    fun `playerTurn succeeds on first roll with empty heldDice`() {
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
            lobbyService.createLobby("TurnRoom1", "Desc", owner.id, 2, 1, 30).let {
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
                check(it is Success)
                it.value
            }
        println(startedRound.match.status)

        println("Match Players: ${startedRound.roundPlayers}")
        val startPlayer = startedRound.roundPlayers[0].id
        val turnNumber = startedRound.currentTurn

        turnService.playerTurn(match.id, 1, turnNumber, startPlayer, emptyList()).let {
            check(it is Success)
            assertNotNull(it.value)
        }
    }

    @Test
    fun `playerTurn rejects when heldDice not empty on first roll`() {
        val owner =
            userService.createUser("Carol", "carol@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Dave", "dave@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("TurnRoom2", "Desc", owner.id, 2, 1, 30).let {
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
                check(it is Success)
                it.value
            }

        println("Match Players: ${startedRound.roundPlayers}")
        val starterPlayer = startedRound.roundPlayers[0].id

        val turnNumber = startedRound.currentTurn

        turnService.playerTurn(
            match.id,
            1,
            turnNumber,
            starterPlayer,
            List(5) { DiceFace.NONE },
        ).also {
            assertIs<Either.Left<*>>(it)
            assertIs<TurnError>(it.value)
        }
    }

    @Test
    fun `playerTurn rejects when caller is not the turn owner`() {
        val owner =
            userService.createUser("Eve", "eve@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Frank", "frank@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("TurnRoom3", "Desc", owner.id, 2, 1, 30).let {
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
                check(it is Success)
                it.value
            }

        println("Match Players: ${startedRound.roundPlayers}")
        val starterPlayer = startedRound.roundPlayers[0].id
        val notFirstPlayer = startedRound.roundPlayers[1].id

        val turnNumber = startedRound.currentTurn

        turnService.playerTurn(match.id, 1, turnNumber, notFirstPlayer, emptyList()).also {
            assertIs<Either.Left<*>>(it)
            assertIs<TurnError.NotPlayerTurn>(it.value)
        }
    }

    @Test
    fun `playerTurn advances to next player's turn after third roll`() {
        val owner =
            userService.createUser("Gina", "gina@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Hank", "hank@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("TurnRoom4", "Desc", owner.id, 2, 1, 30).let {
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
                check(it is Success)
                it.value
            }

        val firstPlayer = startedRound.roundPlayers[0].id
        val secondPlayer = startedRound.roundPlayers[1].id

        val turnNumber = startedRound.currentTurn

        // 1st roll
        turnService.playerTurn(match.id, 1, turnNumber, firstPlayer, emptyList()).let {
            check(it is Success)
        }
        // 2nd roll
        turnService.playerTurn(match.id, 1, turnNumber, firstPlayer, emptyList()).let {
            check(it is Success)
        }
        // 3rd roll -> should advance to next player's turn and return that turn
        turnService.playerTurn(match.id, 1, turnNumber, firstPlayer, emptyList()).let {
            check(it is Success)
            it.value
        }
        val final =
            turnService.playerTurn(match.id, 1, turnNumber + 1, secondPlayer, emptyList()).let {
                check(it is Success)
                it.value
            }

        assertTrue(final.turn.player.id != firstPlayer)
    }

    @Test
    fun `playerTurn returns RoundNotFound for invalid match id`() {
        turnService.playerTurn(999999, 1, 1, 1, List(5) { DiceFace.NONE }).also {
            assertIs<Either.Left<*>>(it)
            assertIs<TurnError.RoundNotFound>(it.value)
        }
    }

    @Test
    fun `playerTurn returns TurnNotFound for invalid turn number`() {
        val owner =
            userService.createUser("Ivy", "ivy@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Jack", "jack@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("TurnRoom5", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }
        lobbyService.joinLobby(lobby.id, other.id).let { check(it is Success) }

        val match =
            matchService.startMatch(lobby.id, owner.id).let {
                check(it is Success)
                it.value
            }

        roundService.startRound(match.id, 1, owner.id).let { check(it is Success) }

        turnService.playerTurn(match.id, 1, 99999, 1, List(5) { DiceFace.NONE }).also {
            assertIs<Either.Left<*>>(it)
            assertIs<TurnError.TurnNotFound>(it.value)
        }
    }
}
