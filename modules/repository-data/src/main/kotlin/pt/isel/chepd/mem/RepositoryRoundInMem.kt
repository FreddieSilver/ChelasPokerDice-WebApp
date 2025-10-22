package chepd.repositoryMem.pt.isel.chepd.mem

import chepd.domain.pt.isel.chepd.domain.Match
import chepd.domain.pt.isel.chepd.domain.Round
import chepd.domain.pt.isel.chepd.domain.User
import pt.isel.chepd.repository.RoundRepository

class RepositoryRoundInMem : RoundRepository {
    private val rounds = mutableListOf<Round>()
    private var nextId = 1

    override fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<User>,
        roundPlayers: List<User>,
    ): Round {
        val round =
            Round(
                id = nextId++,
                match = match,
                roundNumber = roundNumber,
                currentTurn = currentTurn,
                totalAnte = totalAnte,
                winner = winner,
                roundPlayers = roundPlayers,
            )
        rounds.add(round)
        return round
    }

    override fun updateRound(round: Round): Round {
        rounds.removeIf { it.match.id == round.match.id && it.roundNumber == round.roundNumber }
        rounds.add(round)
        return round
    }

    override fun findAllByMatch(matchId: Int): List<Round> {
        return rounds.filter { it.match.id == matchId }
    }

    override fun findById(id: Int): Round? {
        return rounds.firstOrNull { it.id == id }
    }

    override fun clear() {
        rounds.clear()
    }

    override fun findByMatch(
        matchId: Int,
        roundNumber: Int,
    ): Round? {
        return rounds.firstOrNull { it.match.id == matchId && it.roundNumber == roundNumber }
    }
}
