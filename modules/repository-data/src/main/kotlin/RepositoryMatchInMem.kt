package chepd.repositoryMem

import chepd.domain.*
import chepd.repository.MatchRepository
import java.time.LocalDateTime

class RepositoryMatchInMem : MatchRepository {
    private val matches = mutableListOf<Match>()
    private var nextId = 1

    override fun createMatch(lobby: Lobby, status: Status, currentRound: Int, createdAt: LocalDateTime): Match {
        val match = Match(
            id = nextId++,
            lobby = lobby,
            status = status,
            currentRound = currentRound,
            createdAt = createdAt,
            roundPlayers = emptyList()
        )
        matches.add(match)
        return match
    }

    override fun updateMatch(match: Match): Match {
        TODO("Not yet implemented")
    }


    override fun findById(id: Int): Match? {
        return matches.firstOrNull { it.id == id }
    }

    override fun findAll(): List<Match> {
        TODO("Not yet implemented")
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
        TODO("Not yet implemented")
    }

}