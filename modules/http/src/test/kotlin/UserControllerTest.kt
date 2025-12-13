package pt.isel.chepd.http

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.http.model.UserCreateTokenInputModel
import pt.isel.chepd.http.model.UserCreateTokenOutputModel
import pt.isel.chepd.http.model.UserHomeOutputModel
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.repository.TransactionManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfig::class, UserController::class)
class UserControllerTest {
    @Autowired
    private lateinit var controllerUser: UserController

    @Autowired
    private lateinit var trxManager: TransactionManager

    @BeforeEach
    fun cleanup() {
        trxManager.run {
            repoUsers.clear()
        }
    }

    @Test
    fun `can create an user, obtain a token, and access user home, and logout`() {
        // given: a user
        val name = "John Rambo"
        val email = "john@rambo.vcom"
        val password = "Password123"
        val inviteCode = "invite"

        // when: creating an user
        // then: the response is a 201 with a proper Location header
        val userId =
            controllerUser.createUser(UserInput(name, email, password, inviteCode)).let { resp ->
                assertEquals(HttpStatus.CREATED, resp.statusCode)
                val location = resp.headers.getFirst(HttpHeaders.LOCATION)
                assertNotNull(location)
                assertTrue(location.startsWith("/api/users"))
                location.split("/").last().toInt()
            }

        // when: creating a token
        // then: the response is a 200
        val token =
            controllerUser.login(UserCreateTokenInputModel(email, password)).let { resp ->
                assertEquals(HttpStatus.OK, resp.statusCode)
                assertIs<UserCreateTokenOutputModel>(resp.body)
                (resp.body as UserCreateTokenOutputModel).token
            }

        // when: getting the user home with a valid token
        // then: the response is a 200 with the proper representation
        val user = User(userId, Name(name), Email(email), PasswordValidationInfo(password))
        controllerUser.userHome(AuthenticatedUser(user, token)).also { resp ->
            assertEquals(HttpStatus.OK, resp.statusCode)
            assertEquals(UserHomeOutputModel(userId, name, email, user.balance), resp.body)
        }

        // when: logging out
        // then: no exception is thrown
        controllerUser.logout(AuthenticatedUser(user, token))
    }

    @Test
    fun `create user returns bad request when email is already in use`() {
        // given: an existing user
        val name = "John Rambo"
        val email = "john@rambo.vcom"
        val password = "Password123"
        val inviteCode = "invite"

        controllerUser.createUser(UserInput(name, email, password, inviteCode))

        // when: creating another user with the same email
        val response = controllerUser.createUser(UserInput("Another User", email, "DifferentPass123", inviteCode))

        // then: the response is a 400 with error message
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("E-mail is already in use", (response.body as Map<*, *>)["title"])
    }

    @Test
    fun `login returns bad request when credentials are invalid`() {
        // given: no users in the system
        val email = "nonexistent@example.com"
        val password = "WrongPassword"

        // when: trying to login with invalid credentials
        val response = controllerUser.login(UserCreateTokenInputModel(email, password))

        // then: the response is a 400 with error message
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("User or password are invalid", (response.body as Map<*, *>)["title"])
    }

    @Test
    fun `create user returns bad request when password is weak`() {
        // given: a weak password
        val name = "John Rambo"
        val email = "john@rambo.vcom"
        val weakPassword = "weak"
        val inviteCode = "invite"

        // when: creating a user with weak password
        val response = controllerUser.createUser(UserInput(name, email, weakPassword, inviteCode))

        // then: the response is a 400 with password requirements message
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(
            "Password should have at least 4 characters, one uppercase letter, one lowercase letter and one number",
            (response.body as Map<*, *>)["title"],
        )
    }
}
