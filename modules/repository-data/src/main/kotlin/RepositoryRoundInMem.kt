package chepd.repositoryMem

import chepd.domain.Match
import chepd.domain.Round
import chepd.domain.User
import chepd.repository.RoundRepository

class RepositoryRoundInMem : RoundRepository {
    private val rounds = mutableListOf<Round>()
    private val playerRepo = RepositoryUserInMem()
    private val matchRepo = RepositoryMatchInMem()
    override fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<User>
    ): Round {
        val round = Round(
            match = match,
            roundNumber = roundNumber,
            currentTurn = currentTurn,
            totalAnte = totalAnte,
            winner = winner
        )
        rounds.add(round)
        return round
    }

    override fun updateRound(round: Round): Round {
        rounds.removeIf { it.match.id == round.match.id && it.roundNumber == round.roundNumber }
        rounds.add(round)
        return round
    }

    override fun findAllByMatch(matchId: Int): List<Round>? {
        return rounds.filter { it.match.id == matchId }
    }

    override fun clear() {
        rounds.clear()
    }

    override fun startNewRound(matchId: Int): Round {
        val match = matchRepo.findById(matchId) ?: throw IllegalArgumentException("Match with id $matchId not found")
        val roundNumber = match.currentRound + 1
        val round = Round(
            match = match,
            roundNumber = roundNumber,
            totalAnte = 0,
            winner = emptyList(),
            currentTurn = 0,
        )
        rounds.add(round)
        return round
    }


    override fun endRound(roundNumber: Int): Round {
        val round = rounds.firstOrNull { it.roundNumber == roundNumber }
            ?: throw IllegalArgumentException("Round with number $roundNumber not found")
        val winningPlayers = mutableListOf<User>()
        // How can this be correctly implemented?
        // User with highest score wins the round
        //val highestScore = round.match.lobby.players.maxOfOrNull { it.calculateScore() } ?: 0
        // Go for everyuser
        for (player in round.match.lobby.players) {
            //if (player.calculateScore() == highestScore) {
            winningPlayers.add(player)
            //}
            val endedRound = round.copy(winner = winningPlayers)
            rounds.removeIf { it.roundNumber == roundNumber }
            rounds.add(endedRound)
            return endedRound
        }
        throw IllegalStateException("No players found in the round")
    }


    override fun findByMatch(matchId: Int, roundNumber: Int): Round? {
        return rounds.firstOrNull { it.match.id == matchId }
    }
}