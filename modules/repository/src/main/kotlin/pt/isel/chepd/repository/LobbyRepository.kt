package pt.isel.chepd.repository


import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Lobby
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.User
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
