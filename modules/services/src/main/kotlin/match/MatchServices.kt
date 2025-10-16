package chepd.services.match

import RoundRepository
import chepd.domain.*
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named

@Named
class MatchServices(
    private val lobbyRepository: LobbyRepository,
    private val matchRepository: MatchRepository,
    private val roundRepository: RoundRepository
) {
    var WAIT_TIME_FOR_LOBBY_START = 5L
    var MINIMUM_ANTE_AMOUNT = 10L

        fun startMatch(lobbyId: Int): Either<MatchError, Match> {
            val lobby = lobbyRepository.findById(lobbyId) ?: return failure(MatchError.MatchNotFound)

            val isFull = lobby.players.size == lobby.expectedUsers
            val timerElapsed = java.time.LocalDateTime.now().isAfter(lobby.createdAt.plusMinutes(WAIT_TIME_FOR_LOBBY_START))
            val enoughPlayers = lobby.players.size >= 2

            if (!(isFull || (enoughPlayers && timerElapsed))) {
                return failure(MatchError.NotEnoughPlayers)
            }

            val match = matchRepository.createMatch(lobby = lobby, Status.PARTICIPATION, currentRound = 0, createdAt = java.time.LocalDateTime.now())
            roundRepository.createRound(match = match, roundNumber = 0, totalAnte = 0)
            return success(match)
        }


    fun payAnte(matchId: Int, matchPlayerId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        val player = match.lobby.players.find { it.id == matchPlayerId } ?: return failure(MatchError.PlayerNotInMatch)
        player.balance >= MINIMUM_ANTE_AMOUNT || return failure(MatchError.PlayerCannotPayAnte)
        //check if player is in match, has enough balance, deduct ante from balance, set matchplayer acitve > true

        return success(match)
    }

    fun startRound(matchId: Int, lobbyOwnerId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        // Check if enough players have paid ante, check if user may start round, set match status to IN_PROGRESS, initialize round and turn
        return success(match)
    }

    fun playerTurn(matchId: Int, matchPlayerId: Int, heldDice: List<DiceFace>): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        // Validate turn, roll dice, allow up to 3 rolls, update player's hand, update turn
        // last turn update round number
        return success(match)
    }

    fun endRound(matchId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        // declare winner, finalize balances, revert var's back to initial state for next round
        return success(match)
    }

    fun endMatch(matchId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        // Set match status to ended, finalize balances, update stats
        return success(match)
    }
}