
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.http.LobbyController
import pt.isel.chepd.http.MatchController
import pt.isel.chepd.http.UserController
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.repository.TransactionManager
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

        val lobbyId =
            createLobbyAndGetId(
                name = "matchRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val resp =
            matchController.createMatch(
                lobbyId,
                AuthenticatedUser(
                    User(
                        ownerId,
                        Name("Owner"),
                        Email("mowner$suffix@example.com"),
                        PasswordValidationInfo("Password123"),
                    ),
                    "",
                ),
            )
        assertEquals(HttpStatus.CREATED, resp.statusCode)
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        assertTrue(loc.startsWith("/api/match/"))
        assertNotNull(resp.body)
    }

    @Test
    fun `createMatch returns 404 when lobby not found`() {
        val resp =
            matchController.createMatch(
                99999,
                AuthenticatedUser(User(1, Name("User"), Email("u@example.com"), PasswordValidationInfo("Password123")), ""),
            )
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
        // controller returns error body as a map with a "title" key
        assertEquals("This lobby id does not exist or can't be found", (resp.body as Map<*, *>)["title"])
    }

    @Test
    fun `createMatch returns 400 when not enough players`() {
        val ownerId = createUserAndGetId("Owner", "mowner2_${System.currentTimeMillis()}@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "smallRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        val resp =
            matchController.createMatch(
                lobbyId,
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("mowner2@example.com"), PasswordValidationInfo("Password123")), ""),
            )
        assertEquals(HttpStatus.BAD_REQUEST, resp.statusCode)
        assertEquals("Not enough players to start the match", (resp.body as Map<*, *>)["title"])
    }

    @Test
    fun `endMatch returns 400 when match not finished and 404 for missing match`() {
        val suffix = System.currentTimeMillis().toString()
        val ownerId = createUserAndGetId("Owner", "mowner3_$suffix@example.com")
        val j1 = createUserAndGetId("J1", "mj3_j1_$suffix@example.com")
        val j2 = createUserAndGetId("J2", "mj3_j2_$suffix@example.com")

        val lobbyId =
            createLobbyAndGetId(
                name = "endRoom",
                userId = ownerId,
                expectedUsers = 3,
                rounds = 1,
                timePerRound = 60,
            )

        joinLobbyAndAssertOk(lobbyId, j1)
        joinLobbyAndAssertOk(lobbyId, j2)

        val startResp =
            matchController.createMatch(
                lobbyId,
                AuthenticatedUser(
                    User(ownerId, Name("Owner"), Email("mowner3_$suffix@example.com"), PasswordValidationInfo("Password123")),
                    "",
                ),
            )
        assertEquals(HttpStatus.CREATED, startResp.statusCode)
        val matchId = getIdFromLocation(startResp)

        // Since the match is not finished / no round played, ending it should fail
        val endResp =
            matchController.endMatch(
                matchId,
                AuthenticatedUser(
                    User(ownerId, Name("Owner"), Email("mowner3_$suffix@example.com"), PasswordValidationInfo("Password123")),
                    "",
                ),
            )
        assertEquals(HttpStatus.BAD_REQUEST, endResp.statusCode)
        assertEquals("Match has not finished yet", (endResp.body as Map<*, *>)["title"])

        // ending again still fails the same way
        val endAgain =
            matchController.endMatch(
                matchId,
                AuthenticatedUser(
                    User(ownerId, Name("Owner"), Email("mowner3_$suffix@example.com"), PasswordValidationInfo("Password123")),
                    "",
                ),
            )
        assertEquals(HttpStatus.BAD_REQUEST, endAgain.statusCode)
        assertEquals("Match has not finished yet", (endAgain.body as Map<*, *>)["title"])

        val missing =
            matchController.endMatch(
                999999,
                AuthenticatedUser(User(1, Name("User"), Email("u@example.com"), PasswordValidationInfo("Password123")), ""),
            )
        assertEquals(HttpStatus.NOT_FOUND, missing.statusCode)
        assertEquals("Match not found", (missing.body as Map<*, *>)["title"])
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
                AuthenticatedUser(User(userId, Name(name), Email("$name@example.com"), PasswordValidationInfo("Password123")), ""),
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
        val resp =
            lobbyController.joinLobby(
                AuthenticatedUser(User(userId, Name("User"), Email("user$userId@example.com"), PasswordValidationInfo("Password123")), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.OK, resp.statusCode)
    }

    private fun getIdFromLocation(resp: org.springframework.http.ResponseEntity<*>): Int {
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        return loc.split("/").last().toInt()
    }
}
