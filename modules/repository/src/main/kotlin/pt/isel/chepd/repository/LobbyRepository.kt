package pt.isel.chepd.repository

import chepd.domain.pt.isel.chepd.domain.Description
import chepd.domain.pt.isel.chepd.domain.Lobby
import chepd.domain.pt.isel.chepd.domain.Name
import chepd.domain.pt.isel.chepd.domain.User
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
