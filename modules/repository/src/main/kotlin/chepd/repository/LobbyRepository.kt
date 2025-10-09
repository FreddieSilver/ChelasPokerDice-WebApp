package chepd.repository

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.domain.User

interface LobbyRepository : Repository<Lobby> {
    fun createLobby(
        name: Name,
        description: Description,
        owner: User,
        nOfUsers: Int,
        rounds: Int,
        timePerRound: Int,
    ): Lobby

    fun updateLobby(lobby: Lobby): Lobby

    fun deletebyID(id: Int): Lobby?
}
