package chepd.repositoryMem

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.domain.User
import chepd.repository.LobbyRepository

class RepositoryLobbyInMem : LobbyRepository {
    private val lobbies = mutableListOf<Lobby>()
    private var nextId = 1

    override fun createLobby(
        name: Name,
        description: Description,
        owner: User,
        nOfUsers: Int,
        rounds: Int,
        timePerRound: Int,
    ): Lobby {
        val lobby =
            Lobby(
                id = nextId++,
                expectedUsers = nOfUsers,
                owner = owner,
                rounds = rounds,
                timePerRound = timePerRound,
                description = description,
                name = name,
            )
        lobbies.add(lobby)
        return lobby
    }

    override fun updateLobby(lobby: Lobby): Lobby {
        TODO("Not yet implemented")
    }

    override fun findById(id: Int): Lobby? {
        return lobbies.firstOrNull { it.id == id }
    }

    override fun findAll(): List<Lobby> {
        return lobbies.toList()
    }

    override fun save(entity: Lobby) {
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
