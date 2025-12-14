package pt.isel.chepd.services.round

import jakarta.inject.Named
import pt.isel.chepd.domain.*
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.event.Event
import pt.isel.chepd.services.event.EventNotificationsService
import pt.isel.chepd.services.event.EventType
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success

@Named
class RoundServices(
    private val trxManager: TransactionManager,
    private val eventService: EventNotificationsService,
) {
    companion object {
        const val MINIMUM_ANTE_AMOUNT = 10
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startRound(
        matchId: Int,
        roundNumber: Int,
        lobbyOwnerId: Int,
    ): Either<RoundError, RoundDTO> {
        return trxManager.run {
            var round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            var match = round.match

            var totalAnte = round.totalAnte
            val eligiblePlayers = match.lobby.players.filter { it.balance >= MINIMUM_ANTE_AMOUNT }

            if (eligiblePlayers.size < MINIMUM_PLAYERS_TO_START) return@run failure(RoundError.NotEnoughPlayers)
            match.currentRound == roundNumber || return@run failure(RoundError.InActiveRound)
            match.status == Status.PARTICIPATION || return@run failure(RoundError.MatchNotInParticipationState)
            match.lobby.owner.id == lobbyOwnerId || return@run failure(RoundError.PlayerCannotStartRound)

            val randomizedPlayers = eligiblePlayers.shuffled()
            val updatedPlayers = mutableListOf<User>()
            for (player in randomizedPlayers) {
                val updatedPlayer = repoUsers.updateUser(player.copy(balance = player.balance - MINIMUM_ANTE_AMOUNT))
                totalAnte += MINIMUM_ANTE_AMOUNT
                updatedPlayers.add(updatedPlayer)
            }
            round = repoRounds.updateRound(round.copy(roundPlayers = updatedPlayers, totalAnte = totalAnte))
            match = round.match

            var turnNumber = 1
            updatedPlayers.forEach { player: User ->
                val turn = repoTurns.createTurn(round = round, player = player, turnNumber = turnNumber)
                repoDiceRolls.createDiceRoll(turn = turn, rollNumber = 1, faces = List(5) { DiceFace.NONE })
                turnNumber++
            }
            match = repoMatches.updateMatch(match.copy(status = Status.ACTIVE))
            repoRounds.updateRound(round.copy(match = match))
            val refreshedRound = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)

            try {
                eventService.notifyLobby(
                    match.lobby.id,
                    Event(
                        type = EventType.ROUND_STARTED,
                        id = match.lobby.id,
                        message = "Round Started",
                        data = mapOf("Round" to RoundDTO.from(refreshedRound))
                    ),
                )
            } catch (_: Throwable) {
                // non-fatal
            }
            success(RoundDTO.from(refreshedRound))
        }
    }

    fun endRound(
        matchId: Int,
        roundNumber: Int,
        ownerId: Int,
    ): Either<RoundError, RoundDTO> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            val match = round.match
            val turns = repoTurns.findAllByRound(round)

            if (match.status != Status.ACTIVE) return@run failure(RoundError.MatchNotActive)
            if (round.currentTurn <= round.roundPlayers.size) return@run failure(RoundError.CannotEndActiveRound)
            if (match.lobby.owner.id != ownerId) return@run failure(RoundError.PlayerCannotEndRound)
            if (turns.isEmpty()) return@run failure(RoundError.TurnNotFound)

            val playerHands =
                turns.map { turn: Turn ->
                    val diceRoll = repoDiceRolls.findByTurn(turn) ?: return@run failure(RoundError.NoValidRolls)
                    val handValue = diceRoll.calculateScore()
                    PlayerHand(turn.player, handValue.first, handValue.second)
                }

            val best = playerHands.maxBy { it.score }
            val winners = playerHands.filter { it.score == best.score }.map { Winner(it.player, it.hand) }

            val pot = round.totalAnte
            val share = pot / winners.size

            repoRounds.updateRound(round.copy(winner = winners))

            round.roundPlayers.forEach { user: User ->
                val playerStats =
                    repoUsers.findPlayerStats(user.id) ?: return@run failure(RoundError.PlayerStatsNotFound)
                if (user in winners.map { it.user }) {
                    repoUsers.updateUser(user.copy(balance = user.balance + share))
                    repoUsers.updatePlayerStats(
                        playerStats.copy(
                            roundsPlayed = playerStats.roundsPlayed + 1,
                            roundsWon = playerStats.roundsWon + 1,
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
                        RoundError.RoundNotFound,
                    )
                sendEventRoundEnded(match.lobby.id, finishedRound)
                success(RoundDTO.from(finishedRound))
            } else {
                val nextRoundNumber = match.currentRound + 1
                val newMatch =
                    repoMatches.updateMatch(
                        match.copy(
                            status = Status.PARTICIPATION,
                            currentRound = nextRoundNumber,
                        ),
                    )
                repoRounds.createRound(
                    match = newMatch,
                    roundNumber = nextRoundNumber,
                    currentTurn = 1,
                    totalAnte = 0,
                    winner = emptyList(),
                    roundPlayers = emptyList(),
                )
                val finishedRound = repoRounds.findByMatch(matchId = match.id, roundNumber = roundNumber) ?: return@run failure(RoundError.RoundNotFound)
                sendEventRoundEnded(match.lobby.id, finishedRound)
                success(RoundDTO.from(finishedRound))
            }
        }
    }

    fun getRound(matchId: Int, roundNumber: Int, playerId:Int ): Either<RoundError, RoundDTO> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(RoundError.RoundNotFound)
            round.match.lobby.players.find { it.id == playerId } ?: return@run failure(RoundError.UserNotFound)
            success(RoundDTO.from(round))
        }
    }

    private fun sendEventRoundEnded(
        lobbyId: Int,
        round: Round,
    ) {
        try {
            eventService.notifyLobby(
                lobbyId,
                Event(
                    type = EventType.ROUND_ENDED,
                    id = lobbyId,
                    message = "Round Ended",
                    data = mapOf("Round" to RoundDTO.from(round)),
                ),
            )
        } catch (_: Throwable) {
            // non-fatal
        }
    }
}
