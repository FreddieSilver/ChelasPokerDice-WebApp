package chepd.services.round

import chepd.domain.*
import chepd.repository.DiceRollRepository
import chepd.repository.MatchRepository
import chepd.repository.RoundRepository
import chepd.repository.TurnRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import kotlin.collections.emptyList

@Named
class RoundServices(
    private val roundRepository: RoundRepository,
    private val matchRepository: MatchRepository,
    private val userRepository: UserRepository,
    private val turnRepository: TurnRepository,
    private val diceRollRepository: DiceRollRepository,
) {
    companion object {
        const val MINIMUM_ANTE_AMOUNT = 10
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun payAnte(
        matchId: Int,
        roundNumber: Int,
        matchPlayerId: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val player = userRepository.findById(matchPlayerId) ?: return failure(RoundError.PlayerNotFound)
        val match = round.match

        match.lobby.players.find { it.id == matchPlayerId } ?: return failure(RoundError.PlayerNotInMatch)
        match.status == Status.PARTICIPATION || return failure(RoundError.RoundAlreadyStarted)
        match.roundPlayers.any { it.id == matchPlayerId } || return failure(RoundError.UnauthorizedAction)
        match.currentRound == roundNumber || return failure(RoundError.UnauthorizedAction)
        player.balance >= MINIMUM_ANTE_AMOUNT || return failure(RoundError.PlayerCannotPayAnte)

        userRepository.updateUser(player.copy(balance = player.balance - MINIMUM_ANTE_AMOUNT))
        matchRepository.addRoundPlayer(matchId = match.id, userId = player)
        val updatedRound = roundRepository.updateRound(round.copy(totalAnte = round.totalAnte + MINIMUM_ANTE_AMOUNT))

        return success(updatedRound)
    }

    fun startRound(
        matchId: Int,
        roundNumber: Int,
        lobbyOwnerId: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val match = round.match

        match.roundPlayers.size >= MINIMUM_PLAYERS_TO_START || return failure(RoundError.NotEnoughPlayers)
        match.status == Status.PARTICIPATION || return failure(RoundError.UnauthorizedAction)
        match.lobby.owner.id == lobbyOwnerId || return failure(RoundError.UnauthorizedAction)

        val randomizedPlayers = match.roundPlayers.shuffled()
        randomizedPlayers.forEachIndexed { index: Int, player: User ->
            val turn = turnRepository.createTurn(round = round, player = player, turnNumber = index + 1)
            diceRollRepository.createDiceRoll(turn = turn, rollNumber = 1, faces = emptyList())
        }
        matchRepository.updateMatch(match.copy(status = Status.ACTIVE))
        val updatedRound = roundRepository.findByMatch(matchId = matchId, roundNumber = roundNumber) ?: return failure(RoundError.RoundNotFound)
        return success(updatedRound)
    }

    fun endRound(
        matchId: Int,
        roundNumber: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val match = round.match
        val turns = turnRepository.findAllByRound(round) ?: return failure(RoundError.TurnNotFound)

        if (turns.isEmpty()) return failure(RoundError.TurnNotFound)

        val playerHands =
            turns.map { turn: Turn ->
                val diceRoll = diceRollRepository.findByTurn(turn) ?: return failure(RoundError.NoValidRolls)
                val score = diceRoll.calculateScore()
                PlayerHand(turn.player, score)
            }

        val best = playerHands.maxByOrNull { it.score } ?: return failure(RoundError.NoValidRolls)
        val winners = playerHands.filter { it.score == best.score }.map { it.player }

        if (winners.isEmpty()) return failure(RoundError.NoValidRolls)


        // split pot equally (integer division); remainder stays in pot or could be assigned to first winner
        val pot = round.totalAnte
        val share = pot / winners.size

        // persist winners on the round
        roundRepository.updateRound(round.copy(winner = winners))

        match.roundPlayers.forEach { user: User -> // move rounds played to roundend
            val playerStats = userRepository.findPlayerStats(user.id) ?: return failure(RoundError.PlayerStatsNotFound)
            if (user in winners) {
                userRepository.updateUser(user.copy(balance = user.balance + share))
                userRepository.updatePlayerStats(
                    playerStats.copy(
                        roundsPlayed = playerStats.roundsPlayed + 1,
                        gamesWon = playerStats.gamesWon + 1,
                        totalEarnings = playerStats.totalEarnings + share,
                    ),
                )
            } else {
                userRepository.updatePlayerStats(playerStats.copy(roundsPlayed = playerStats.roundsPlayed + 1))
            }
        }

        val maxRounds = match.lobby.rounds
        return if (match.currentRound >= maxRounds) {
            matchRepository.updateMatch(match.copy(status = Status.FINISHED))
            val finishedRound = roundRepository.findByMatch(matchId = match.id, roundNumber = roundNumber) ?: return failure(RoundError.RoundNotFound)
            success(finishedRound)
        } else {
            val nextRoundNumber = match.currentRound + 1
            val newMatch =
                matchRepository.updateMatch(
                    match.copy(status = Status.PARTICIPATION, currentRound = nextRoundNumber, roundPlayers = emptyList()),
                )
            val newRound =
                roundRepository.createRound(
                    match = newMatch,
                    roundNumber = nextRoundNumber,
                    currentTurn = 1,
                    totalAnte = 0,
                    winner = emptyList(),
                )
            success(newRound)
        }
    }
}
