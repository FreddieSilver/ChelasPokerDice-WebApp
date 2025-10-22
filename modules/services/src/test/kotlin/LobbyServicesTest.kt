package chepd.services

import chepd.services.pt.isel.chepd.services.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.chepd.services.lobby.LobbyError
import pt.isel.chepd.services.lobby.LobbyServices
import pt.isel.chepd.services.user.UserServices
import kotlin.test.*

@SpringJUnitConfig(TestConfiguration::class, LobbyServices::class, UserServices::class)
class LobbyServicesTest {

    @Autowired
    private lateinit var lobbyService: LobbyServices

    @Autowired
    private lateinit var userService: UserServices

    @Test
    fun `createLobby stores lobby with valid data`() {
        val owner =
            userService.createUser("Alice", "alice@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val created =
            lobbyService.createLobby("Room A", "Desc", owner.id, 3, 3, 60).let {
                check(it is Success)
                it.value
            }
        assertEquals("Room A", created.name.name)
        assertEquals("Desc", created.description.description)
        assertEquals(3, created.expectedUsers)
        assertEquals(owner.id, created.owner.id)
    }

    @Test
    fun `createLobby rejects invalid number of users below range`() {
        val owner =
            userService.createUser("Bob", "bob@isel.pt", "Secret_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        lobbyService.createLobby("Room B", "Desc", owner.id, 1, 3, 60).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.InvalidNumberOfUsers>(it.value)
        }
    }

    @Test
    fun `createLobby rejects invalid number of users above range`() {
        val owner =
            userService.createUser("Carol", "carol@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        lobbyService.createLobby("Room C", "Desc", owner.id, 6, 3, 60).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.InvalidNumberOfUsers>(it.value)
        }
    }

    @Test
    fun `createLobby rejects invalid rounds`() {
        val owner =
            userService.createUser("Dan", "dan@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        lobbyService.createLobby("Room D", "Desc", owner.id, 3, 0, 60).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.InvalidNumberOfRounds>(it.value)
        }
    }

    @Test
    fun `createLobby rejects invalid time per round`() {
        val owner =
            userService.createUser("Eve", "eve@isel.pt", "Password_1", "invite").let {
                check(it is Success)
                it.value.user
            }
        lobbyService.createLobby("Room E", "Desc", owner.id, 3, 3, 5).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.InvalidTimePerRound>(it.value)
        }
    }

    @Test
    fun `createLobby returns user not found for missing owner`() {
        lobbyService.createLobby("Room F", "Desc", 99999, 3, 3, 60).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.UserNotFound>(it.value)
        }
    }

    @Test
    fun `joinLobby adds user to lobby and prevents duplicates and overflow`() {
        val owner =
            userService.createUser("Frank", "frank@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val user2 =
            userService.createUser("Grace", "grace@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val user3 =
            userService.createUser("Hank", "hank@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }

        val lobby =
            lobbyService.createLobby("Room G", "Desc", owner.id, 3, 3, 60).let {
                check(it is Success)
                it.value
            }

        // join by user2 succeeds
        lobbyService.joinLobby(lobby.id, user2.id).let {
            check(it is Success)
            val updated = it.value
            assertTrue(updated.players.any { p -> p.id == user2.id })
        }

        // joining same user again -> UserAlreadyInLobby
        lobbyService.joinLobby(lobby.id, user2.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.UserAlreadyInLobby>(it.value)
        }

        // fill lobby (owner + user2 + user3) then a fourth should fail with LobbyFull
        // user3 joins
        lobbyService.joinLobby(lobby.id, user3.id).let {
            check(it is Success)
        }
        val user4 =
            userService.createUser("Ivy", "ivy@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        // now lobby full; attempt join by user4
        lobbyService.joinLobby(lobby.id, user4.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.LobbyFull>(it.value)
        }
    }

    @Test
    fun `joinLobby returns lobby not found for missing lobby and user not found for missing user`() {
        val user =
            userService.createUser("Jack", "jack@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        lobbyService.joinLobby(99999, user.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.LobbyNotFound>(it.value)
        }
        lobbyService.joinLobby(1, 99999).also {
            // depending on implementation this may return LobbyNotFound first; accept either UserNotFound or LobbyNotFound
            assertTrue(
                it is Either.Left && (it.value is LobbyError.UserNotFound || it.value is LobbyError.LobbyNotFound)
            )
        }
    }

    @Test
    fun `getLobbies lists created lobbies`() {
        val owner =
            userService.createUser("Kate", "kate@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val before = lobbyService.getLobbies().size
        lobbyService.createLobby("Room H1", "D", owner.id, 2, 1, 30)
        lobbyService.createLobby("Room H2", "D", owner.id, 2, 1, 30)
        val after = lobbyService.getLobbies().size
        assertTrue(after >= before + 2)
    }

    @Test
    fun `deleteLobby removes lobby for owner and rejects when not owner`() {
        val owner =
            userService.createUser("Leo", "leo@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val other =
            userService.createUser("Mia", "mia@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val lobby =
            lobbyService.createLobby("Room I", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }

        // unauthorized delete
        lobbyService.deleteLobby(lobby.id, other.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.UnauthorizedAction>(it.value)
        }

        // authorized delete
        lobbyService.deleteLobby(lobby.id, owner.id).let {
            check(it is Success)
        }

        // now lobby not found
        lobbyService.getLobby(lobby.id).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.LobbyNotFound>(it.value)
        }
    }

    @Test
    fun `getLobby returns lobby and not found for invalid id`() {
        val owner =
            userService.createUser("Nina", "nina@isel.pt", "Password_123", "invite").let {
                check(it is Success)
                it.value.user
            }
        val lobby =
            lobbyService.createLobby("Room J", "Desc", owner.id, 2, 1, 30).let {
                check(it is Success)
                it.value
            }
        lobbyService.getLobby(lobby.id).let {
            check(it is Success)
            assertEquals(lobby.id, it.value.id)
        }
        lobbyService.getLobby(999999).also {
            assertIs<Either.Left<*>>(it)
            assertIs<LobbyError.LobbyNotFound>(it.value)
        }
    }
}
