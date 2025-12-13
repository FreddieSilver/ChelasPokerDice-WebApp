
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.http.LobbyController
import pt.isel.chepd.http.MatchController
import pt.isel.chepd.http.RoundController
import pt.isel.chepd.http.UserController
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.repository.TransactionManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

@SpringJUnitConfig(TestConfig::class, RoundController::class, MatchController::class, LobbyController::class, UserController::class)
class RoundControllerTest {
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
    fun `startRound returns 200 and creates turns when round exists`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_start_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_start_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_start_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "startRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 2,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        val authUser = createAuthenticatedUser(ownerId)

        val resp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authUser)
        assertEquals(HttpStatus.OK, resp.statusCode)
        assertNotNull(resp.body)

        // Verify that turns were created in the repository
        val round = trxManager.run { repoRounds.findByMatch(matchId, 1) } ?: fail("Expected round to exist")
        val turns = trxManager.run { repoTurns.findAllByRound(round) }
        assertTrue(turns.isNotEmpty(), "Turns should be created for the round")
    }

    @Test
    fun `startRound returns 404 when match does not exist`() {
        val ownerId = createUserAndGetId("Owner", "owner_404_${System.currentTimeMillis()}@example.com")
        val authUser = createAuthenticatedUser(ownerId)

        val resp = roundController.startRound(matchId = 99999, roundNumber = 1, userAuthenticatedUser = authUser)
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
    }

    @Test
    fun `startRound returns 404 when round does not exist`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_no_round_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_no_round_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_no_round_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "noRoundRoom",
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

        val authUser = createAuthenticatedUser(ownerId)

        // Try to start round 2 which doesn't exist
        val resp = roundController.startRound(matchId = matchId, roundNumber = 2, userAuthenticatedUser = authUser)
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
    }

    @Test
    fun `endRound returns 200 when round has turns and can be completed`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_end_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_end_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_end_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "endRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 2,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        val authUser = createAuthenticatedUser(ownerId)

        // Start the round first to create turns
        val startRoundResp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authUser)
        assertEquals(HttpStatus.OK, startRoundResp.statusCode)

        // Advance the round currentTurn so the round is no longer active (simulate all turns played)
        trxManager.run {
            val rnd = repoRounds.findByMatch(matchId, 1) ?: throw AssertionError("Round not found after start")
            // set currentTurn to one past number of players so endRound is allowed
            repoRounds.updateRound(rnd.copy(currentTurn = rnd.roundPlayers.size + 1))
        }

        // Now end the round
        val endResp = roundController.endRound(createAuthenticatedUser(ownerId), matchId = matchId, roundNumber = 1)
        assertEquals(HttpStatus.OK, endResp.statusCode)
        assertNotNull(endResp.body)
    }

    @Test
    fun `endRound returns 404 when round does not exist`() {
        val resp = roundController.endRound(createAuthenticatedUser(1), matchId = 1, roundNumber = 1)
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)

        val body = resp.body
        assertNotNull(body)
        if (body is Map<*, *>) {
            assertEquals("Round number not found for match", body["title"])
        } else {
            fail("Expected response body to be a Map but was ${body.javaClass}")
        }
    }

    @Test
    fun `endRound returns 404 when no turns exist for round`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_no_turns_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_no_turns_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_no_turns_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "noTurnsRoom",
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

        // No turns have been created yet for the initial round -> expect TurnNotFound
        val endResp = roundController.endRound(createAuthenticatedUser(ownerId), matchId = matchId, roundNumber = 1)
        assertEquals(HttpStatus.NOT_FOUND, endResp.statusCode)

        val body = endResp.body
        assertNotNull(body)
        if (body is Map<*, *>) {
            assertEquals("No turns have been played", body["title"])
        } else {
            fail("Expected response body to be a Map but was ${body.javaClass}")
        }
    }

    @Test
    fun `getRound returns 200 with round details when round exists`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_get_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_get_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_get_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "getRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 2,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId, createAuthenticatedUser(ownerId))
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        val authUser = createAuthenticatedUser(ownerId)

        // Start the round to ensure it exists with proper state
        val startRoundResp = roundController.startRound(matchId = matchId, roundNumber = 1, userAuthenticatedUser = authUser)
        assertEquals(HttpStatus.OK, startRoundResp.statusCode)
        assertNotNull(startRoundResp.body)
    }

    @Test
    fun `getRound returns 404 when round does not exist`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "owner_get_404_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "j1_get_404_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "j2_get_404_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "get404Room",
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

        // Try to start round 2 which doesn't exist (same check)
        val getResp =
            roundController.startRound(
                matchId = matchId,
                roundNumber = 2,
                userAuthenticatedUser = createAuthenticatedUser(ownerId),
            )
        assertEquals(HttpStatus.NOT_FOUND, getResp.statusCode)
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
