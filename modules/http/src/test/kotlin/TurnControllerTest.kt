import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.http.LobbyController
import pt.isel.chepd.http.MatchController
import pt.isel.chepd.http.RoundController
import pt.isel.chepd.http.TurnController
import pt.isel.chepd.http.UserController
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.repository.TransactionManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

@SpringJUnitConfig(
    TestConfig::class,
    TurnController::class,
    RoundController::class,
    MatchController::class,
    LobbyController::class,
    UserController::class,
)
class TurnControllerTest {
    @Autowired
    private lateinit var turnController: TurnController

    @Autowired
    private lateinit var roundController: RoundController

    @Autowired
    private lateinit var matchController: MatchController

    @Autowired
    private lateinit var lobbyController: LobbyController

    @Autowired
    private lateinit var userController: UserController

    @Autowired
    private lateinit var trxManager: TransactionManager

    @BeforeEach
    fun cleanup() {
        trxManager.run {
            repoUsers.clear()
            repoLobbies.clear()
            repoMatches.clear()
            repoRounds.clear()
        }
    }

    @Test
    fun `playerTurn first roll returns 200 and dice roll payload`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_turn_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_turn_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_turn_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "turnRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        // start round which creates turns and initial diceRolls
        val authOwner = createAuthenticatedUser(ownerId)
        val startRoundResp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authOwner)
        assertEquals(HttpStatus.OK, startRoundResp.statusCode)

        // pick a turn for a player
        val round = trxManager.run { repoRounds.findByMatch(matchId, 1) } ?: fail("Expected round to exist")
        val turns = trxManager.run { repoTurns.findAllByRound(round) }
        assertTrue(turns.isNotEmpty())
        val turn = turns.first()

        // player starts their turn with empty heldDice (first roll)
        val resp = turnController.playerTurn(matchId, 1, turn.turnNumber, emptyList(), createAuthenticatedUser(turn.player.id))
        assertEquals(HttpStatus.OK, resp.statusCode)
        assertNotNull(resp.body)
    }

    @Test
    fun `playerTurn first roll with held dice returns 400 NoStartingDice`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_turn2_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_turn2_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_turn2_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "turnRoom2",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        // start round which creates turns and initial diceRolls
        val authOwner = createAuthenticatedUser(ownerId)
        val startRoundResp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authOwner)
        assertEquals(HttpStatus.OK, startRoundResp.statusCode)

        val round = trxManager.run { repoRounds.findByMatch(matchId, 1) } ?: fail("Expected round to exist")
        val turns = trxManager.run { repoTurns.findAllByRound(round) }
        val turn = turns.first()

        val resp = turnController.playerTurn(matchId, 1, turn.turnNumber, listOf(DiceFace.ACE), createAuthenticatedUser(turn.player.id))
        assertEquals(HttpStatus.BAD_REQUEST, resp.statusCode)
        assertEquals("Cannot hold dice on first roll", (resp.body as Map<*, *>)["title"])
    }

    @Test
    fun `getTurn returns 200 when user is part of match`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_turn3_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_turn3_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_turn3_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "turnRoom3",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        val authOwner = createAuthenticatedUser(ownerId)
        val startRoundResp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authOwner)
        assertEquals(HttpStatus.OK, startRoundResp.statusCode)

        val round = trxManager.run { repoRounds.findByMatch(matchId, 1) } ?: fail("Expected round to exist")
        val turns = trxManager.run { repoTurns.findAllByRound(round) }
        val turn = turns.first()

        val resp = turnController.getTurn(matchId, 1, turn.turnNumber, createAuthenticatedUser(turn.player.id))
        assertEquals(HttpStatus.OK, resp.statusCode)
        assertNotNull(resp.body)
    }

    // --- Helpers ---

    private fun createUserAndGetId(
        name: String,
        email: String,
    ): Int {
        val resp = userController.createUser(UserInput(name, email, "Password123", "invite"))
        return getIdFromLocation(resp)
    }

    private fun createLobbyAndGetId(
        name: String,
        userId: Int,
        expectedUsers: Int,
        rounds: Int,
        timePerRound: Int,
        description: String = "desc",
    ): Int {
        val resp =
            lobbyController.createLobby(
                createAuthenticatedUser(userId),
                LobbyInput(
                    expectedUsers = expectedUsers,
                    rounds = rounds,
                    timePerRound = timePerRound,
                    name = name,
                    description = description,
                ),
            )
        return getIdFromLocation(resp)
    }

    private fun joinLobbyAndAssertOk(
        lobbyId: Int,
        userId: Int,
    ) {
        val resp = lobbyController.joinLobby(createAuthenticatedUser(userId), lobbyId)
        assertEquals(HttpStatus.OK, resp.statusCode)
    }

    private fun getIdFromLocation(resp: ResponseEntity<*>): Int {
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        return loc.split("/").last().toInt()
    }

    private fun createAuthenticatedUser(userId: Int): AuthenticatedUser {
        val user =
            User(
                id = userId,
                name = Name("TestUser"),
                email = Email("test@test.test"),
                passwordValidationInfo = PasswordValidationInfo(validationInfo = "test"),
            )
        return AuthenticatedUser(user, token = "test-token")
    }
}
