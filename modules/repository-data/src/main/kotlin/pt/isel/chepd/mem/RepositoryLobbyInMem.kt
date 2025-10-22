package chepd.repositoryMem.pt.isel.chepd.mem

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.Lobby
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.User
import pt.isel.chepd.repository.LobbyRepository
import java.time.Instant

class RepositoryLobbyInMem : LobbyRepository {
    private val lobbies = mutableListOf<Lobby>()
    private var nextId = 1

    override fun createLobby(
        name: Name,
        description: Description,
        owner: User,
        expectedUsers: Int,
        rounds: Int,
        timePerRound: Int,
        createdAt: Instant,
    ): Lobby {
        val lobby =
            Lobby(
                id = nextId++,
                expectedUsers = expectedUsers,
                owner = owner,
                players = listOf(owner),
                rounds = rounds,
                timePerRound = timePerRound,
                description = description,
                name = name,
                createdAt = createdAt,
            )
        lobbies.add(lobby)
        return lobby
    }

    override fun findById(id: Int): Lobby? {
        return lobbies.firstOrNull { it.id == id }
    }

    override fun findAll(): List<Lobby> {
        return lobbies.toList()
    }

    override fun update(entity: Lobby) {
        lobbies.removeIf { it.id == entity.id }
        lobbies.add(entity)
    }

    override fun deleteById(id: Int) {
        lobbies.removeIf { it.id == id }
    }

    override fun clear() {
        lobbies.clear()
        nextId = 1
    }
}
