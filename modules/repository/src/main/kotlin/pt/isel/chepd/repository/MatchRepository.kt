package pt.isel.chepd.repository

import chepd.domain.pt.isel.chepd.domain.Lobby
import chepd.domain.pt.isel.chepd.domain.Match
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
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

    fun addRoundPlayer(
        matchId: Int,
        user: User,
    ): Match?
}
