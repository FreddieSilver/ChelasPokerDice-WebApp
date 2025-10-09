package chepd.repository

import chepd.domain.Description
import chepd.domain.Either
import chepd.domain.Failure
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.domain.Success

interface LobbyRepository :Repository<Lobby> {
    fun createLobby(name: Name, description: Description): Lobby

    fun updateLobby(lobby: Lobby): Lobby

    fun getLobbyById(id: Int): Lobby

    fun deletebyID(id: Int): Either<Failure, Success>
}