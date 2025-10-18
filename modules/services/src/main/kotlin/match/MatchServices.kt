package chepd.services.match

import chepd.domain.Match
import chepd.domain.Round
import chepd.domain.Status
import chepd.domain.User
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.RoundRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import java.time.Duration
import java.time.Instant

@Named
class MatchServices(
    private val lobbyRepository: LobbyRepository,
    private val matchRepository: MatchRepository,
    private val roundRepository: RoundRepository,
    private val userRepository: UserRepository,
) {
    companion object {
        const val WAIT_TIME_FOR_LOBBY_START_MINUTES = 5L
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startMatch(lobbyId: Int): Either<MatchError, Match> {
        val lobby = lobbyRepository.findById(lobbyId) ?: return failure(MatchError.MatchNotFound)

        val isFull = lobby.players.size == lobby.expectedUsers
        val timerElapsed =
            Instant.now().isAfter(lobby.createdAt.plus(Duration.ofMinutes(WAIT_TIME_FOR_LOBBY_START_MINUTES)))
        val enoughPlayers = lobby.players.size >= MINIMUM_PLAYERS_TO_START

        if (!(isFull || (enoughPlayers && timerElapsed))) {
            return failure(MatchError.NotEnoughPlayers)
        }

        val match =
            matchRepository.createMatch(
                lobby = lobby,
                Status.PARTICIPATION,
                currentRound = 0,
                createdAt = java.time.LocalDateTime.now(),
            )
        roundRepository.createRound(
            match = match,
            roundNumber = 1,
            currentTurn = 1,
            totalAnte = 0,
            winner = emptyList(),
        )
        return success(match)
    }

    fun endMatch(matchId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        val rounds = roundRepository.findAllByMatch(matchId) ?: return failure(MatchError.RoundsNotFound)

        match.status == Status.FINISHED || return failure(MatchError.UnauthorizedAction)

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

        match.roundPlayers.forEach { p: User ->
            val playerStats = userRepository.findPlayerStats(p.id) ?: return failure(MatchError.PlayerStatsNotFound)
            if (p.id in winnersByEarnings) {
                userRepository.updatePlayerStats(
                    playerStats.copy(gamesPlayed = playerStats.gamesPlayed + 1, gamesWon = playerStats.gamesWon + 1),
                )
            } else {
                userRepository.updatePlayerStats(playerStats.copy(gamesPlayed = playerStats.gamesPlayed + 1))
            }
        }

        return success(match)
    }
}
