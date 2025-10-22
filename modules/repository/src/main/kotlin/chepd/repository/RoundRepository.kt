package chepd.repository

import chepd.domain.Match
import chepd.domain.Round
import chepd.domain.User

interface RoundRepository {
    fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<User>,
        roundPlayers: List<User>
    ): Round

    fun updateRound(round: Round): Round

    fun findByMatch(
        matchId: Int,
        roundNumber: Int,
    ): Round?

    fun findAllByMatch(matchId: Int): List<Round>

    fun findById(id: Int): Round?

    fun clear()
}
