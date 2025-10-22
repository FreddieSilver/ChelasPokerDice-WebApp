package pt.isel.chepd.services.match

import chepd.domain.pt.isel.chepd.domain.Match
import chepd.domain.pt.isel.chepd.domain.Round
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.User
import pt.isel.chepd.repository.TransactionManager
import chepd.services.pt.isel.chepd.services.Either
import chepd.services.pt.isel.chepd.services.failure
import chepd.services.pt.isel.chepd.services.success
import jakarta.inject.Named
import java.time.Duration
import java.time.Instant

@Named
class MatchServices(
    private val trxManager: TransactionManager
) {
    companion object {
        const val WAIT_TIME_FOR_LOBBY_START_MINUTES = 5L
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startMatch(lobbyId: Int): Either<MatchError, Match> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(MatchError.MatchNotFound)

            val isFull = lobby.players.size == lobby.expectedUsers
            val timerElapsed =
                Instant.now().isAfter(lobby.createdAt.plus(Duration.ofMinutes(WAIT_TIME_FOR_LOBBY_START_MINUTES)))
            val enoughPlayers = lobby.players.size >= MINIMUM_PLAYERS_TO_START

            if (!(isFull || (enoughPlayers && timerElapsed))) {
                return@run failure(MatchError.NotEnoughPlayers)
            }

            val match =
                repoMatches.createMatch(
                    lobby = lobby,
                    Status.PARTICIPATION,
                    currentRound = 0,
                    createdAt = java.time.LocalDateTime.now(),
                )
            repoRounds.createRound(
                match = match,
                roundNumber = 1,
                currentTurn = 1,
                totalAnte = 0,
                winner = emptyList(),
                roundPlayers = emptyList()
            )
            success(match)
        }
    }

    fun endMatch(matchId: Int): Either<MatchError, Match> {
        return trxManager.run {
            val match = repoMatches.findById(matchId) ?: return@run failure(MatchError.MatchNotFound)
            val rounds = repoRounds.findAllByMatch(matchId)

            match.status == Status.FINISHED || return@run failure(MatchError.UnauthorizedAction)

            val earnings = mutableMapOf<Int, Int>()
            rounds.forEach { r: Round ->
                if (r.winner.isNotEmpty()) {
                    val share = if (r.totalAnte > 0) r.totalAnte / r.winner.size else 0
                    r.winner.forEach { w ->
                        earnings[w.id] = earnings.getOrDefault(w.id, 0) + share
                    }
                }
            }
            val maxEarnings = earnings.values.maxOrNull() ?: 0
            val winnersByEarnings = earnings.filter { it.value == maxEarnings && maxEarnings > 0 }.keys
            match.lobby.players.forEach { p: User ->
                val playerStats = repoUsers.findPlayerStats(p.id) ?: return@run failure(MatchError.PlayerStatsNotFound)
                if (p.id in winnersByEarnings) {
                    repoUsers.updatePlayerStats(
                        playerStats.copy(
                            gamesPlayed = playerStats.gamesPlayed + 1,
                            gamesWon = playerStats.gamesWon + 1
                        ),
                    )
                } else {
                    repoUsers.updatePlayerStats(playerStats.copy(gamesPlayed = playerStats.gamesPlayed + 1))
                }
            }
            success(match)
        }
    }
}
