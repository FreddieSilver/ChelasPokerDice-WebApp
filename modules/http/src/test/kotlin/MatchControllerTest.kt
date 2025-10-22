package chepd.http


import pt.isel.chepd.http.UserController
import pt.isel.chepd.repository.TransactionManager
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.http.LobbyController
import pt.isel.chepd.http.MatchController
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.http.model.UserInput
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfig::class, MatchController::class, LobbyController::class, UserController::class)
class MatchControllerTest {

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
        }
    }

    @Test
    fun `createMatch returns 201 when lobby has enough players`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "mowner$suffix@example.com")
        val j1 = createUserAndGetId("J1", "mj1_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "mj2_$suffix@example.com")

        val lobbyId = createLobbyAndGetId(
            name = "matchRoom",
            userId = ownerId,
            expectedUsers = 3,
            rounds = 1,
            timePerRound = 60
        )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val resp = matchController.createMatch(lobbyId)
        assertEquals(HttpStatus.CREATED, resp.statusCode)
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        assertTrue(loc.startsWith("/api/match/"))
        assertNotNull(resp.body)
    }

    @Test
    fun `createMatch returns 404 when lobby not found`() {
        val resp = matchController.createMatch(99999)
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
        assertEquals("Match not found", resp.body)
    }

    @Test
    fun `createMatch returns 400 when not enough players`() {
        val ownerId = createUserAndGetId("Owner", "mowner2_${System.currentTimeMillis()}@example.com")

        val lobbyId = createLobbyAndGetId(
            name = "smallRoom",
            userId = ownerId,
            expectedUsers = 3, // no joins performed
            rounds = 1,
            timePerRound = 60
        )

        val resp = matchController.createMatch(lobbyId)
        assertEquals(HttpStatus.BAD_REQUEST, resp.statusCode)
        assertEquals("Not enough players to start the match", resp.body)
    }

    @Test
    fun `endMatch returns 400 when match not finished and 404 for missing match`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "mowner3_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "mj3_j1_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "mj3_j2_$suffix@example.com")

        val lobbyId = createLobbyAndGetId(
            name = "endRoom",
            userId = ownerId,
            expectedUsers = 3,
            rounds = 1,
            timePerRound = 60
        )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp = matchController.createMatch(lobbyId)
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        // Since the match is not finished / no round played, ending it should fail
        val endResp = matchController.endMatch(matchId)
        assertEquals(HttpStatus.BAD_REQUEST, endResp.statusCode)
        assertEquals("Unable to end match", endResp.body)

        // ending again still fails the same way
        val endAgain = matchController.endMatch(matchId)
        assertEquals(HttpStatus.BAD_REQUEST, endAgain.statusCode)
        assertEquals("Unable to end match", endAgain.body)

        val missing = matchController.endMatch(999999)
        assertEquals(HttpStatus.NOT_FOUND, missing.statusCode)
        assertEquals("Match not found", missing.body)
    }

    // --- Helpers ---

    private fun createUserAndGetId(name: String, email: String): Int {
        val resp = userController.createUser(UserInput(name, email, "Password123", "invite"))
        return getIdFromLocation(resp)
    }

    private fun createLobbyAndGetId(
        name: String,
        userId: Int,
        expectedUsers: Int,
        rounds: Int,
        timePerRound: Int,
        description: String = "desc"
    ): Int {
        val resp = lobbyController.createLobby(
            LobbyInput(
                name = name,
                description = description,
                userId = userId,
                expectedUsers = expectedUsers,
                rounds = rounds,
                timePerRound = timePerRound
            )
        )
        return getIdFromLocation(resp)
    }

    private fun joinLobbyAndAssertOk(lobbyId: Int, userId: Int) {
        val resp = lobbyController.joinLobby(lobbyId, userId)
        assertEquals(HttpStatus.OK, resp.statusCode)
    }

    private fun getIdFromLocation(resp: org.springframework.http.ResponseEntity<*>): Int {
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        return loc.split("/").last().toInt()
    }
}