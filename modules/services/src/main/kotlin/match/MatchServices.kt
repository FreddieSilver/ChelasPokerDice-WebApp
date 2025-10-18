package chepd.services.match

import RoundRepository
import TurnRepository
import chepd.domain.*
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named

@Named
class MatchServices(
    private val lobbyRepository: LobbyRepository,
    private val matchRepository: MatchRepository,
    private val roundRepository: RoundRepository,
    private val userRepository: UserRepository,
    private val turnRepository: TurnRepository,
) {
    companion object {
        const val WAIT_TIME_FOR_LOBBY_START = 5L
        const val MINIMUM_ANTE_AMOUNT = 10L
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startMatch(lobbyId: Int): Either<MatchError, Match> {
            val lobby = lobbyRepository.findById(lobbyId) ?: return failure(MatchError.MatchNotFound)

            val isFull = lobby.players.size == lobby.expectedUsers
            val timerElapsed = java.time.LocalDateTime.now().isAfter(lobby.createdAt.plusMinutes(WAIT_TIME_FOR_LOBBY_START))
            val enoughPlayers = lobby.players.size >= MINIMUM_PLAYERS_TO_START

            if (!(isFull || (enoughPlayers && timerElapsed))) {
                return failure(MatchError.NotEnoughPlayers)
            }

            val match = matchRepository.createMatch(lobby = lobby, Status.PARTICIPATION, currentRound = 0, createdAt = java.time.LocalDateTime.now())
            roundRepository.createRound(match = match, roundNumber = 1, currentTurn = 1, totalAnte = 0, winner = emptyList<User>())
            return success(match)
        }

    fun endMatch(match: Match): Either<MatchError, Match> {
        val updatedMatch = matchRepository.updateMatchStatus(matchId = match.id, status = Status.FINISHED)  ?: return failure(MatchError.MatchNotFound)
        val rounds = roundRepository.findByMatch(match.id) ?: emptyList()
        val winCounts = mutableMapOf<Int, Int>()
        val earnings = mutableMapOf<Int, Int>()

        rounds.forEach { r: Round ->
            r.winner.forEach { w ->
                winCounts[w.id] = winCounts.getOrDefault(w.id, 0) + 1
            }
            if (r.winner.isNotEmpty()) {
                val share = if (r.totalAnte > 0) r.totalAnte / r.winner.size else 0
                r.winner.forEach { w ->
                    earnings[w.id] = earnings.getOrDefault(w.id, 0) + share
                }
            }
        }
        val maxWins = winCounts.values.maxOrNull() ?: 0
        val winners = winCounts.filter { it.value == maxWins && maxWins > 0 }.keys
        val roundsPlayedCount = rounds.size

        updatedMatch.roundPlayers.forEach { p: User ->
            userRepository.incrementGamesPlayed(id = p.id, gamePlayed = 1, roundPlayed = roundsPlayedCount)
        }

        winCounts.forEach { (playerId, wins) ->
            userRepository.incrementRoundsWon(playerId, wins)
        }

        winners.forEach { winnerId ->
            userRepository.incrementGamesWon(winnerId, 1)
        }

        earnings.forEach { (playerId, total) ->
            if (total != 0) {
                userRepository.incrementTotalEarnings(playerId, total)
            }
        }

        return success(updatedMatch)
    }


}