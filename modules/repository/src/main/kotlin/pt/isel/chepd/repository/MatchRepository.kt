package pt.isel.chepd.repository


import pt.isel.chepd.domain.Lobby
import pt.isel.chepd.domain.Match
import pt.isel.chepd.domain.Status
import java.time.LocalDateTime

interface MatchRepository {
    fun createMatch(
        lobby: Lobby,
        status: Status,
        currentRound: Int,
        createdAt: LocalDateTime,
    ): Match

    fun updateMatch(match: Match): Match

    fun findById(id: Int): Match?

    fun findAll(): List<Match>

    fun save(entity: Match)

    fun deleteById(id: Int)

    fun clear()

    fun findByLobbyId(lobbyId: Int): Match?

}
