package chepd.repositoryMem

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.repository.LobbyRepository

class RepositoryLobbyInMem : LobbyRepository {
    private val lobbies = mutableListOf<Lobby>()
    private var nextId = 1

    override fun createLobby(name: Name, description: Description): Lobby {
        TODO("Not yet implemented")
    }

    override fun updateLobby(lobby: Lobby): Lobby {
        TODO("Not yet implemented")
    }

    override fun getLobbyById(id: Int): Lobby {
        TODO("Not yet implemented")
    }

    override fun deletebyID(id: Int): Either<Failure, Success> {
        TODO("Not yet implemented")
    }

    override fun findById(id: Int): Lobby? {
        TODO("Not yet implemented")
    }

    override fun findAll(): List<Lobby> {
        TODO("Not yet implemented")
    }

    override fun save(entity: Lobby) {
        TODO("Not yet implemented")
    }

    override fun deleteById(id: Int) {
        TODO("Not yet implemented")
    }

    override fun clear() {
        TODO("Not yet implemented")
    }
}