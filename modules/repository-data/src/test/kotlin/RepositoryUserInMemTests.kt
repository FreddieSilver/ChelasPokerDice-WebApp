package chepd.repositoryMem

import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.Token
import chepd.domain.pt.isel.chepd.domain.TokenValidationInfo
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryUserInMem
import org.junit.jupiter.api.Assertions.assertEquals
import java.time.Instant
import kotlin.test.Test

class RepositoryUserInMemTests {
    @Test
    fun `test createUser adds to list findAll returns all`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        assertEquals(1, user.id)
        val user2 = repo.createUser(Name("User2"), Email("User2@gmail.com"), PasswordValidationInfo("Password 2"))
        assertEquals(2, user2.id)
        val allUsers = repo.findAll()
        assertEquals(2, allUsers.size)
        assertEquals(user, allUsers[0])
        assertEquals(user2, allUsers[1])
    }

    @Test
    fun `test Delete And Create Gives Different ID`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val user2 = repo.createUser(Name("User2"), Email("User2@gmail.com"), PasswordValidationInfo("Password 2"))
        assertEquals(user.id, 1)
        repo.deleteById(user.id)
        val user3 = repo.createUser(Name("User3"), Email("User3@gmail.com"), PasswordValidationInfo("Password 3"))
        assertEquals(user2.id, 2)
        assertEquals(user3.id, 3)
    }

    @Test
    fun `test FindByEmail Finds Correct User`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val user2 = repo.createUser(Name("User2"), Email("User2@gmail.com"), PasswordValidationInfo("Password 2"))
        val foundUser = repo.findByEmail("User1@gmail.com")
        assertEquals(user, foundUser)
        val foundUser2 = repo.findByEmail("User2@gmail.com")
        assertEquals(user2, foundUser2)
        val notFoundUser = repo.findByEmail("User3@gmail.com")
        assertEquals(null, notFoundUser)
    }

    @Test
    fun `test Clear Empties List`() {
        val repo = RepositoryUserInMem()
        repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        repo.createUser(Name("User2"), Email("User2@gmail.com"), PasswordValidationInfo("Password 2"))
        assertEquals(2, repo.findAll().size)
        repo.clear()
        assertEquals(0, repo.findAll().size)
    }

    @Test
    fun `test save updates user`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val updatedUser =
            user.copy(
                name = Name("UpdatedUser1"),
                email = Email("User1@gmail.com"),
                passwordValidationInfo = PasswordValidationInfo("NewPassword 1"),
            )
        repo.update(updatedUser)
        val foundUser = repo.findById(user.id)
        assertEquals(updatedUser, foundUser)
    }

    @Test
    fun `find by id returns null if not found`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val foundUser = repo.findById(user.id + 1)
        assertEquals(null, foundUser)
    }

    @Test
    fun `delete by id removes user`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        assertEquals(1, repo.findAll().size)
        repo.deleteById(user.id)
        assertEquals(0, repo.findAll().size)
    }

    @Test
    fun `delete by id does nothing if id not found`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        assertEquals(1, repo.findAll().size)
        repo.deleteById(user.id + 1)
        assertEquals(1, repo.findAll().size)
    }

    @Test
    fun `createToken and getToken work`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val token1 =
            repo.createToken(
                Token(TokenValidationInfo("Fortnite"), userId = user.id, createdAt = Instant.now(), lastUsedAt = Instant.now()),
                10,
            )
        assertEquals(token1, repo.getTokenByTokenValidationInfo(TokenValidationInfo("Fortnite"))?.second)
    }

    @Test
    fun `createToken removes oldest token when max exceeded`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val token1 =
            repo.createToken(
                Token(
                    TokenValidationInfo("Token1"),
                    userId = user.id,
                    createdAt = Instant.now(),
                    lastUsedAt = Instant.now(),
                ),
                2,
            )
        val token2 =
            repo.createToken(
                Token(
                    TokenValidationInfo("Token2"),
                    userId = user.id,
                    createdAt = Instant.now(),
                    lastUsedAt = Instant.now(),
                ),
                2,
            )
        // This should remove token1
        val token3 =
            repo.createToken(
                Token(
                    TokenValidationInfo("Token3"),
                    userId = user.id,
                    createdAt = Instant.now(),
                    lastUsedAt = Instant.now(),
                ),
                2,
            )
        assertEquals(null, repo.getTokenByTokenValidationInfo(TokenValidationInfo("Token1")))
        assertEquals(token2, repo.getTokenByTokenValidationInfo(TokenValidationInfo("Token2"))?.second)
        assertEquals(token3, repo.getTokenByTokenValidationInfo(TokenValidationInfo("Token3"))?.second)
    }

    @Test
    fun `updateTokenLastUsed updates the last used time`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        var token =
            repo.createToken(
                Token(TokenValidationInfo("Token1"), userId = user.id, createdAt = Instant.now(), lastUsedAt = Instant.now()),
                10,
            )
        val newLastUsed = Instant.now().plusSeconds(3600)
        repo.updateTokenLastUsed(token, newLastUsed)
        val foundToken = repo.getTokenByTokenValidationInfo(TokenValidationInfo("Token1"))
        assertEquals(newLastUsed, foundToken?.second?.lastUsedAt)
    }

    @Test
    fun `removeTokenByValidationInfo removes the token`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        val token =
            repo.createToken(
                Token(TokenValidationInfo("Token1"), userId = user.id, createdAt = Instant.now(), lastUsedAt = Instant.now()),
                10,
            )
        assertEquals(1, repo.removeTokenByValidationInfo(TokenValidationInfo("Token1")))
        assertEquals(null, repo.getTokenByTokenValidationInfo(TokenValidationInfo("Token1")))
    }

    @Test
    fun `removeTokenByValidationInfo returns 0 if token not found`() {
        val repo = RepositoryUserInMem()
        val user = repo.createUser(Name("User1"), Email("User1@gmail.com"), PasswordValidationInfo("Password 1"))
        repo.createToken(Token(TokenValidationInfo("Token1"), userId = user.id, createdAt = Instant.now(), lastUsedAt = Instant.now()), 10)
        assertEquals(0, repo.removeTokenByValidationInfo(TokenValidationInfo("NonExistentToken")))
    }
}
