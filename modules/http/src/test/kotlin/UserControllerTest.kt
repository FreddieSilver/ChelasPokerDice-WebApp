package chepd.http

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import chepd.domain.pt.isel.chepd.domain.AuthenticatedUser
import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.User
import chepd.http.model.UserCreateTokenInputModel
import chepd.http.model.UserCreateTokenOutputModel
import chepd.http.model.UserHomeOutputModel
import chepd.http.model.UserInput
import chepd.http.pt.isel.chepd.http.UserController
import pt.isel.chepd.repository.TransactionManager
import java.time.Instant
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

        // when: creating an user
        // then: the response is a 201 with a proper Location header
        val userId =
            controllerUser.createUser(UserInput(name, email, password)).let { resp ->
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
        controllerUser.userHome(AuthenticatedUser(user, token, Instant.now())).also { resp ->
            assertEquals(HttpStatus.OK, resp.statusCode)
            assertEquals(UserHomeOutputModel(userId, name, email), resp.body)
        }

        // when: logging out
        // then: no exception is thrown
        controllerUser.logout(AuthenticatedUser(user, token, Instant.now()) )
    }

    @Test
    fun `create user returns bad request when email is already in use`() {
        // given: an existing user
        val name = "John Rambo"
        val email = "john@rambo.vcom"
        val password = "Password123"

        controllerUser.createUser(UserInput(name, email, password))

        // when: creating another user with the same email
        val response = controllerUser.createUser(UserInput("Another User", email, "DifferentPass123"))

        // then: the response is a 400 with error message
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("Email already in use", response.body)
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
        assertEquals("User or password are invalid", response.body)
    }

    @Test
    fun `create user returns bad request when password is weak`() {
        // given: a weak password
        val name = "John Rambo"
        val email = "john@rambo.vcom"
        val weakPassword = "weak"

        // when: creating a user with weak password
        val response = controllerUser.createUser(UserInput(name, email, weakPassword))

        // then: the response is a 400 with password requirements message
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(
            "Password should have at least 8 characters, one uppercase letter, one lowercase letter and one number",
            response.body
        )
    }
}