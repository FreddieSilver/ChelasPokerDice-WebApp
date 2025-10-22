package chepd.repositoryMem.pt.isel.chepd.mem

import chepd.domain.pt.isel.chepd.domain.Lobby
import chepd.domain.pt.isel.chepd.domain.Match
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import pt.isel.chepd.repository.MatchRepository
import java.time.LocalDateTime

class RepositoryMatchInMem : MatchRepository {
    private val matches = mutableListOf<Match>()
    private var nextId = 1

    override fun createMatch(
        lobby: Lobby,
        status: Status,
        currentRound: Int,
        createdAt: LocalDateTime,
    ): Match {
        val match =
            Match(
                id = nextId++,
                lobby = lobby,
                status = status,
                currentRound = currentRound,
                createdAt = createdAt,
                roundPlayers = emptyList(),
            )
        matches.add(match)
        return match
    }

    override fun updateMatch(match: Match): Match {
        save(match)
        return match
    }

    override fun findById(id: Int): Match? {
        return matches.firstOrNull { it.id == id }
    }

    override fun findAll(): List<Match> {
        return matches.toList()
    }

    override fun save(entity: Match) {
        matches.removeIf { it.id == entity.id }
        matches.add(entity)
    }

    override fun deleteById(id: Int) {
        matches.removeIf { it.id == id }
    }

    override fun clear() {
        matches.clear()
        nextId = 1
    }

    override fun findByLobbyId(lobbyId: Int): Match? {
        return matches.firstOrNull { it.lobby.id == lobbyId }
    }

    override fun addRoundPlayer(
        matchId: Int,
        user: User,
    ): Match? {
        val match = findById(matchId) ?: return null
        val updatedMatch =
            match.copy(
                roundPlayers = match.roundPlayers + user,
            )
        save(updatedMatch)
        return updatedMatch
    }
}
