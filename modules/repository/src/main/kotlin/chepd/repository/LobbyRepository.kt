package chepd.repository

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.domain.User
import java.time.Instant

interface LobbyRepository : Repository<Lobby> {
    fun createLobby(
        name: Name,
        description: Description,
        owner: User,
        expectedUsers: Int,
        rounds: Int,
        timePerRound: Int,
        createdAt: Instant,
    ): Lobby
}
