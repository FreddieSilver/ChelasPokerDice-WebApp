package chepd.services.round

import chepd.domain.*
import chepd.repository.TransactionManager
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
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
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            val match = round.match
            lateinit var testMatch: Match

            var totalAnte = round.totalAnte
            for (player in match.lobby.players) {
                if (player.balance >= MINIMUM_ANTE_AMOUNT) {
                    repoUsers.updateUser(player.copy(balance = player.balance - MINIMUM_ANTE_AMOUNT))
                    totalAnte += MINIMUM_ANTE_AMOUNT
                    testMatch = repoMatches.addRoundPlayer(matchId = match.id, userId = player) ?: return@run failure(RoundError.UnauthorizedAction)
                }
            }
            val roundWithAnte =repoRounds.updateRound(round.copy(totalAnte = totalAnte))

            testMatch.roundPlayers.size >= MINIMUM_PLAYERS_TO_START || return@run failure(RoundError.NotEnoughPlayers)
            testMatch.status == Status.PARTICIPATION || return@run failure(RoundError.UnauthorizedAction)
            testMatch.lobby.owner.id == lobbyOwnerId || return@run failure(RoundError.UnauthorizedAction)

            val randomizedPlayers = testMatch.roundPlayers.shuffled()
            randomizedPlayers.forEachIndexed { index: Int, player: User ->
                val turn = repoTurns.createTurn(round = roundWithAnte, player = player, turnNumber = index + 1)
                repoDiceRolls.createDiceRoll(turn = turn, rollNumber = 1, faces = emptyList())
            }
            repoMatches.updateMatch(testMatch.copy(status = Status.ACTIVE))
            val updatedRound = repoRounds.findByMatch(matchId = matchId, roundNumber = roundNumber)
                ?: return@run failure(RoundError.RoundNotFound)
            success(updatedRound)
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


            // split pot equally (integer division); remainder stays in pot or could be assigned to first winner
            val pot = round.totalAnte
            val share = pot / winners.size

            // persist winners on the round
            repoRounds.updateRound(round.copy(winner = winners))

            match.roundPlayers.forEach { user: User -> // move rounds played to roundend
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
                            currentRound = nextRoundNumber,
                            roundPlayers = emptyList()
                        ),
                    )
                val newRound =
                    repoRounds.createRound(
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
}
