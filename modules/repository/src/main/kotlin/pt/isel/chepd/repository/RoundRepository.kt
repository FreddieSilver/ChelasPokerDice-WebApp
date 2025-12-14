package pt.isel.chepd.repository

import pt.isel.chepd.domain.Match
import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.User
import pt.isel.chepd.domain.Winner

interface RoundRepository {
    fun createRound(
        match: Match,
        roundNumber: Int,
        currentTurn: Int,
        totalAnte: Int,
        winner: List<Winner>,
        roundPlayers: List<User>,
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
