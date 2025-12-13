
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.*
import pt.isel.chepd.http.LobbyController
import pt.isel.chepd.http.UserController
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.repository.TransactionManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfig::class, LobbyController::class, UserController::class)
class LobbyControllerTest {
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
        }
    }

    @Test
    fun `createLobby returns 400 when invalid number of users`() {
        // create a user to be the lobby owner
        val ownerId =
            userController.createUser(UserInput("Owner", "owner@example.com", "Password123", "invite")).let { resp ->
                assertEquals(HttpStatus.CREATED, resp.statusCode)
                val location = resp.headers.getFirst(HttpHeaders.LOCATION)
                assertNotNull(location)
                assertTrue(location.startsWith("/api/users"))
                location.split("/").last().toInt()
            }

        val input =
            LobbyInput(
                // Invalid number of users
                expectedUsers = 10,
                rounds = 1,
                timePerRound = 60,
                name = "room",
                description = "desc",
            )

        val resp =
            lobbyController.createLobby(
                AuthenticatedUser(
                    User(
                        ownerId,
                        Name("Owner"),
                        Email("owner@example.com"),
                        PasswordValidationInfo("Password123"),
                        10,
                    ),
                    "",
                ),
                input,
            )
        assertEquals(HttpStatus.BAD_REQUEST, resp.statusCode)
        assertEquals("Number of users must be between 2 and 6", (resp.body as Map<*, *>)["title"])
    }

    @Test
    fun `deleteLobby returns 404 when lobby not found`() {
        val resp =
            lobbyController.deleteLobby(
                AuthenticatedUser(User(1, Name("User"), Email("u@example.com"), PasswordValidationInfo("p"), 10), ""),
                1,
            )
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
        assertEquals("Lobby not found", (resp.body as Map<*, *>)["title"])
    }

    @Test
    fun `getLobby returns 404 when lobby does not exist`() {
        val resp = lobbyController.getLobby(99)
        assertEquals(HttpStatus.NOT_FOUND, resp.statusCode)
    }

    @Test
    fun `joinLobby returns 404 when user not found`() {
        // create owner and lobby
        val ownerId =
            userController.createUser(UserInput("Owner", "owner2@example.com", "Password123", "invite")).let { resp ->
                assertEquals(HttpStatus.CREATED, resp.statusCode)
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val lobbyId =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner2@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 3,
                    rounds = 1,
                    timePerRound = 60,
                    name = "room2",
                    description = "desc",
                ),
            ).let { resp ->
                assertEquals(HttpStatus.CREATED, resp.statusCode)
                val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
                assertNotNull(loc)
                loc.split("/").last().toInt()
            }

        // attempt to join with non-existent user id
        val joinResp =
            lobbyController.joinLobby(
                AuthenticatedUser(User(999, Name("Ghost"), Email("ghost@example.com"), PasswordValidationInfo("p"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.NOT_FOUND, joinResp.statusCode)
        assertEquals("User not found", (joinResp.body as Map<*, *>)["title"])
    }

    @Test
    fun `joinLobby returns 200 when user successfully joins`() {
        // create owner and second user
        val ownerId =
            userController.createUser(UserInput("Owner", "owner3@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }
        val joinerId =
            userController.createUser(UserInput("Joiner", "joiner@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val lobbyId =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner3@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 3,
                    rounds = 1,
                    timePerRound = 60,
                    name = "room3",
                    description = "desc",
                ),
            ).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val joinResp =
            lobbyController.joinLobby(
                AuthenticatedUser(User(joinerId, Name("Joiner"), Email("joiner@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.OK, joinResp.statusCode)
        assertNotNull(joinResp.body)
    }

    @Test
    fun `createLobby returns 201 and Location header on success`() {
        val ownerId =
            userController.createUser(UserInput("Owner", "owner4@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val resp =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner4@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 3,
                    rounds = 2,
                    timePerRound = 60,
                    name = "successRoom",
                    description = "desc",
                ),
            )

        assertEquals(HttpStatus.CREATED, resp.statusCode)
        val loc = resp.headers.getFirst(HttpHeaders.LOCATION)
        assertNotNull(loc)
        assertTrue(loc.startsWith("/api/lobbies/"))
        assertNotNull(resp.body)
    }

    @Test
    fun `getLobbies returns ok after creating lobbies`() {
        val ownerId =
            userController.createUser(UserInput("Owner", "owner5@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        lobbyController.createLobby(
            AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner5@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
            LobbyInput(
                expectedUsers = 3,
                rounds = 2,
                timePerRound = 60,
                name = "listRoom",
                description = "desc",
            ),
        )

        val resp = lobbyController.getLobbies()
        assertEquals(HttpStatus.OK, resp.statusCode)
    }

    @Test
    fun `deleteLobby returns 204 when owner deletes lobby`() {
        val ownerId =
            userController.createUser(UserInput("Owner", "owner6@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val lobbyId =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner6@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 3,
                    rounds = 1,
                    timePerRound = 60,
                    name = "toDelete",
                    description = "desc",
                ),
            ).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val delResp =
            lobbyController.deleteLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner6@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.NO_CONTENT, delResp.statusCode)
    }

    @Test
    fun `joinLobby returns conflict when user already in lobby`() {
        val ownerId =
            userController.createUser(UserInput("Owner", "owner7@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }
        val joinerId =
            userController.createUser(UserInput("Joiner", "joiner2@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        val lobbyId =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner7@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 3,
                    rounds = 1,
                    timePerRound = 60,
                    name = "dupJoin",
                    description = "desc",
                ),
            ).let { resp -> resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt() }

        // first join succeeds
        val first =
            lobbyController.joinLobby(
                AuthenticatedUser(User(joinerId, Name("Joiner"), Email("joiner2@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.OK, first.statusCode)

        // second join of same user fails with conflict
        val second =
            lobbyController.joinLobby(
                AuthenticatedUser(User(joinerId, Name("Joiner"), Email("joiner2@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.CONFLICT, second.statusCode)
        assertEquals("User already in lobby", (second.body as Map<*, *>)["title"])
    }

    @Test
    fun `joinLobby returns conflict when lobby is full`() {
        val ownerId =
            userController.createUser(UserInput("Owner", "owner8@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }
        val joiner1 =
            userController.createUser(UserInput("J1", "j1@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }
        val joiner2 =
            userController.createUser(UserInput("J2", "j2@example.com", "Password123", "invite")).let { resp ->
                resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt()
            }

        // create lobby with expectedUsers = 2 (owner + one joiner)
        val lobbyId =
            lobbyController.createLobby(
                AuthenticatedUser(User(ownerId, Name("Owner"), Email("owner8@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                LobbyInput(
                    expectedUsers = 2,
                    rounds = 1,
                    timePerRound = 60,
                    name = "fullRoom",
                    description = "desc",
                ),
            ).let { resp -> resp.headers.getFirst(HttpHeaders.LOCATION)!!.split("/").last().toInt() }

        // one join fills the lobby
        val j1 =
            lobbyController.joinLobby(
                AuthenticatedUser(User(joiner1, Name("J1"), Email("j1@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.OK, j1.statusCode)

        // another join should return conflict (lobby full)
        val j2 =
            lobbyController.joinLobby(
                AuthenticatedUser(User(joiner2, Name("J2"), Email("j2@example.com"), PasswordValidationInfo("Password123"), balance = 100), ""),
                lobbyId,
            )
        assertEquals(HttpStatus.CONFLICT, j2.statusCode)
        assertEquals("Lobby is full", (j2.body as Map<*, *>)["title"])
    }
}
