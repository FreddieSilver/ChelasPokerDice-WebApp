package chepd.repository

import chepd.domain.Lobby
import chepd.domain.Match
import chepd.domain.Status
import chepd.domain.User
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
        userId: User,
    ): Match?
}
