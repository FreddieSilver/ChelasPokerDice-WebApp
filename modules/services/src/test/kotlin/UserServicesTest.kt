package chepd.services

import chepd.services.pt.isel.chepd.services.Either
import chepd.services.pt.isel.chepd.services.Success
import pt.isel.chepd.services.user.TokenError
import pt.isel.chepd.services.user.UserServices
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringJUnitConfig(TestConfiguration::class, UserServices::class)
class UserServicesTest {

    @Autowired
    private lateinit var service: UserServices

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    fun `createUser stores user and encodes password`() {
        val user =
            service.createUser("Alice", "alice@isel.pt", "Password_123","invite").let {
                check(it is Success)
                it.value
            }
        assertEquals("Alice", user.user.name.name)
        assertEquals("alice@isel.pt", user.user.email.email)
        assertTrue(passwordEncoder.matches("Password_123", user.user.passwordValidationInfo.validationInfo))
    }

    @Test
    fun `createToken returns token for valid credentials`() {
        service.createUser("Bob", "bob@isel.pt", "Secret_123","invite")
        val tokenInfo =
            service.createToken("bob@isel.pt", "Secret_123").let {
                check(it is Success)
                it.value
            }
        assertTrue(tokenInfo.token.isNotBlank())
        assertTrue(tokenInfo.expiresAt.isAfter(Instant.now()))
    }

    @Test
    fun `getUserByToken returns user for valid token`() {
        val user =
            service.createUser("Carol", "carol@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value
            }
        val tokenInfo =
            service.createToken("carol@isel.pt", "Password_123").let {
                check(it is Success)
                it.value
            }
        val found = service.getUserByToken(tokenInfo.token)
        assertNotNull(found)
        assertEquals(user.user.id, found.id)
    }

    @Test
    fun `revokeToken removes token`() {
        service.createUser("Dave", "dave@isel.pt", "Password_123", "invite")
        val tokenInfo =
            service.createToken("dave@isel.pt", "Password_123").let {
                check(it is Success)
                it.value
            }
        val revoked = service.revokeToken(tokenInfo.token)
        assertTrue(revoked)
        val found = service.getUserByToken(tokenInfo.token)
        assertNull(found)
    }

    @Test
    fun `createToken throws for invalid password`() {
        service.createUser("Eve", "eve@isel.pt", "Password_1","invite")
        service.createToken("eve@isel.pt", "wrongpw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `createToken throws for non-existent email`() {
        service.createToken("notfound@isel.pt", "pw").also {
            assertIs<Either.Left<*>>(it)
            assertIs<TokenError.UserOrPasswordAreInvalid>(it.value)
        }
    }

    @Test
    fun `getUserByToken returns null for invalid token`() {
        val result = service.getUserByToken("invalidtoken")
        assertNull(result)
    }
}