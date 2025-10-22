package pt.isel.chepd.services.match

import chepd.domain.pt.isel.chepd.domain.DiceFace
import chepd.domain.pt.isel.chepd.domain.PlayerHand
import chepd.domain.pt.isel.chepd.domain.Round
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.Turn
import chepd.domain.pt.isel.chepd.domain.User
import chepd.services.pt.isel.chepd.services.Either
import chepd.services.pt.isel.chepd.services.failure
import chepd.services.pt.isel.chepd.services.success
import jakarta.inject.Named
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.round.RoundError
import kotlin.collections.emptyList

@Named
class RoundServices(
    private val trxManager : TransactionManager
) {
    companion object {
        const val MINIMUM_ANTE_AMOUNT = 10
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startRound(
        matchId: Int,
        roundNumber: Int,
        lobbyOwnerId: Int,
    ): Either<RoundError, Round> {
        return trxManager.run {
            var round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            var match = round.match

            var totalAnte = round.totalAnte
            for (player in match.lobby.players) {
                if (player.balance >= MINIMUM_ANTE_AMOUNT) {
                    val updatedPlayer = repoUsers.updateUser(player.copy(balance = player.balance - MINIMUM_ANTE_AMOUNT))
                    totalAnte += MINIMUM_ANTE_AMOUNT
                    round = repoRounds.updateRound(round.copy(roundPlayers = round.roundPlayers + updatedPlayer))
                }
            }
            round =repoRounds.updateRound(round.copy(totalAnte = totalAnte))
            match = round.match

            round.roundPlayers.size >= MINIMUM_PLAYERS_TO_START || return@run failure(RoundError.NotEnoughPlayers)
            match.status == Status.PARTICIPATION || return@run failure(RoundError.UnauthorizedAction)
            match.lobby.owner.id == lobbyOwnerId || return@run failure(RoundError.UnauthorizedAction)

            val randomizedPlayers = round.roundPlayers.shuffled()
            randomizedPlayers.forEachIndexed { index: Int, player: User ->
                val turn = repoTurns.createTurn(round = round, player = player, turnNumber = index + 1)
                repoDiceRolls.createDiceRoll(turn = turn, rollNumber = 1, faces = List(5) { DiceFace.NONE })
            }
            match = repoMatches.updateMatch(match.copy(status = Status.ACTIVE))
            repoRounds.updateRound(round.copy(match = match))
            val updatedRound = repoRounds.findByMatch(matchId, roundNumber)
                ?.copy(match = match)
            success(updatedRound ?: return@run failure(RoundError.RoundNotFound))
        }
    }

    fun endRound(
        matchId: Int,
        roundNumber: Int,
    ): Either<RoundError, Round> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            val match = round.match
            val turns = repoTurns.findAllByRound(round) ?: return@run failure(RoundError.TurnNotFound)

            if (turns.isEmpty()) return@run failure(RoundError.TurnNotFound)

            val playerHands =
                turns.map { turn: Turn ->
                    val diceRoll = repoDiceRolls.findByTurn(turn) ?: return@run failure(RoundError.NoValidRolls)
                    val score = diceRoll.calculateScore()
                    PlayerHand(turn.player, score)
                }

            val best = playerHands.maxByOrNull { it.score } ?: return@run failure(RoundError.NoValidRolls)
            val winners = playerHands.filter { it.score == best.score }.map { it.player }

            if (winners.isEmpty()) return@run failure(RoundError.NoValidRolls)

            val pot = round.totalAnte
            val share = pot / winners.size

            repoRounds.updateRound(round.copy(winner = winners))

            round.roundPlayers.forEach { user: User ->
                val playerStats =
                    repoUsers.findPlayerStats(user.id) ?: return@run failure(RoundError.PlayerStatsNotFound)
                if (user in winners) {
                    repoUsers.updateUser(user.copy(balance = user.balance + share))
                    repoUsers.updatePlayerStats(
                        playerStats.copy(
                            roundsPlayed = playerStats.roundsPlayed + 1,
                            gamesWon = playerStats.gamesWon + 1,
                            totalEarnings = playerStats.totalEarnings + share,
                        ),
                    )
                } else {
                    repoUsers.updatePlayerStats(playerStats.copy(roundsPlayed = playerStats.roundsPlayed + 1))
                }
            }

            val maxRounds = match.lobby.rounds
            return@run if (match.currentRound >= maxRounds) {
                repoMatches.updateMatch(match.copy(status = Status.FINISHED))
                val finishedRound =
                    repoRounds.findByMatch(matchId = match.id, roundNumber = roundNumber) ?: return@run failure(
                        RoundError.RoundNotFound
                    )
                success(finishedRound)
            } else {
                val nextRoundNumber = match.currentRound + 1
                val newMatch =
                    repoMatches.updateMatch(
                        match.copy(
                            status = Status.PARTICIPATION,
                            currentRound = nextRoundNumber
                        ),
                    )
                val newRound =
                    repoRounds.createRound(
                        match = newMatch,
                        roundNumber = nextRoundNumber,
                        currentTurn = 1,
                        totalAnte = 0,
                        winner = emptyList(),
                        roundPlayers = emptyList()
                    )
                success(newRound)
            }
        }
    }
}
