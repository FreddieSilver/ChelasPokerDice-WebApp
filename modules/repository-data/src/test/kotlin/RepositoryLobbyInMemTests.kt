package chepd.repositoryMem

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.Email
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.PasswordValidationInfo
import chepd.domain.pt.isel.chepd.domain.User
import chepd.repositoryMem.pt.isel.chepd.mem.RepositoryLobbyInMem
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class RepositoryLobbyInMemTests {
    @Test
    fun testcreateLobbyAndSeeId() {
        val user = User(1, Name("name"), Email("email@gmail.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        val id =
            repo.createLobby(
                Name("myLobby"),
                Description("Very cool lobby"),
                user,
                4,
                2,
                90,
                createdAt = LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val id2 =
            repo.createLobby(
                Name("myLobby2"),
                Description("Very cool lobby2"),
                user,
                4,
                2,
                90,
                createdAt = LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        assertEquals(1, id.id)
        assertEquals(2, id2.id)
    }

    @Test
    fun testFindById() {
        val user = User(1, Name("name"), Email("email@email.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        val lobby =
            repo.createLobby(
                Name("myLobby"),
                Description("Very cool lobby"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val foundLobby = repo.findById(lobby.id)
        assertTrue { foundLobby != null }
        assertEquals(lobby.id, foundLobby?.id)
    }

    @Test
    fun testFindAll() {
        val user = User(1, Name("name"), Email("email@email.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        val lobby =
            repo.createLobby(
                Name("myLobby"),
                Description("Very cool lobby"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val lobby2 =
            repo.createLobby(
                Name("myLobby2"),
                Description("Very cool lobby2"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val allLobbies = repo.findAll()
        assertEquals(2, allLobbies.size)
        assertEquals(lobby, allLobbies[0])
        assertEquals(lobby2, allLobbies[1])
    }

    @Test
    fun findByIdShouldReturnNullForNonExistentId() {
        val repo = RepositoryLobbyInMem()
        val foundLobby = repo.findById(999)
        assertTrue { foundLobby == null }
    }

    @Test
    fun saveShouldUpdateExistingLobby() {
        val user = User(1, Name("name"), Email("email@gmail.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        val lobby =
            repo.createLobby(
                Name("Lobby"),
                Description("Description"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        val updatedLobby = lobby.copy(name = Name("UpdatedLobby"))
        repo.update(updatedLobby)
        val foundLobby = repo.findById(lobby.id)
        assertEquals("UpdatedLobby", foundLobby?.name?.name)
    }

    @Test
    fun deleteByIdShouldRemoveLobby() {
        val user = User(1, Name("name"), Email("email@gmail.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        val lobby =
            repo.createLobby(
                Name("Lobby"),
                Description("Description"),
                user,
                4,
                2,
                90,
                LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
            )
        repo.deleteById(lobby.id)
        val foundLobby = repo.findById(lobby.id)
        assertTrue { foundLobby == null }
    }

    @Test
    fun clearShouldRemoveAllLobbies() {
        val user = User(1, Name("name"), Email("email@gmail.com"), PasswordValidationInfo("password"))
        val repo = RepositoryLobbyInMem()
        repo.createLobby(
            Name("Lobby1"),
            Description("Description1"),
            user,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
        )
        repo.createLobby(
            Name("Lobby2"),
            Description("Description2"),
            user,
            4,
            2,
            90,
            LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC),
        )
        repo.clear()
        val allLobbies = repo.findAll()
        assertTrue(allLobbies.isEmpty())
    }
}
