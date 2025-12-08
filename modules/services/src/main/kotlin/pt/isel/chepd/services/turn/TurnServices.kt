package pt.isel.chepd.services.turn


import jakarta.inject.Named
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.DiceRoll
import pt.isel.chepd.domain.Status
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.event.Event
import pt.isel.chepd.services.event.EventNotificationsService
import pt.isel.chepd.services.event.EventType
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success

@Named
class TurnServices(
    private val trxManager: TransactionManager,
    private val eventService: EventNotificationsService
) {
    fun playerTurn(
        matchId: Int,
        roundNumber: Int,
        turnNumber: Int,
        matchPlayerId: Int,
        heldDice: List<DiceFace>,
    ): Either<TurnError, DiceRoll> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(TurnError.RoundNotFound)
            val turn = repoTurns.findByRound(round, turnNumber) ?: return@run failure(TurnError.TurnNotFound)

            turn.player.id == matchPlayerId || return@run failure(TurnError.NotPlayerTurn)
            round.currentTurn == turnNumber || return@run failure(TurnError.InactiveTurn)
            round.match.status == Status.ACTIVE || return@run failure(TurnError.MatchNotInActiveState)
            val diceRoll = repoDiceRolls.findByTurn(turn) ?: return@run failure(TurnError.DiceNotFound)
            val currentRollNumber = diceRoll.rollNumber

            val newDiceRoll: DiceRoll
            val lobbyId = round.match.lobby.id
            when (currentRollNumber) {
                1 -> {
                    if (heldDice.isNotEmpty()) return@run failure(TurnError.NoStartingDice)
                    newDiceRoll = diceRoll.roll()
                    eventThrower(lobbyId, newDiceRoll)
                    repoDiceRolls.updateDiceRoll(newDiceRoll)
                }

                2, 3 -> {
                    val available = diceRoll.faces
                    if (heldDice.any { it !in available }) return@run failure(TurnError.NotOwnedDice)

                    newDiceRoll = diceRoll.roll(heldDice)
                    repoDiceRolls.updateDiceRoll(newDiceRoll)
                    eventThrower(lobbyId, newDiceRoll)
                    if (currentRollNumber == 3) {
                        val nextTurnNumber = round.currentTurn + 1
                        val updatedRound = round.copy(currentTurn = nextTurnNumber)
                        repoRounds.updateRound(round = updatedRound)
                        val nextTurn = repoTurns.findByRound(updatedRound, nextTurnNumber)
                        nextTurnEvent(lobbyId, nextTurn)
                    }
                }

                else -> return@run failure(TurnError.TurnsExhausted)
            }
            success(newDiceRoll)
        }
    }

    fun getTurns(matchId: Int, roundNumber: Int): List<Turn> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run emptyList()
            repoTurns.findAllByRound(round)
        }
    }

    private fun eventThrower(lobbyId: Int, diceRoll: DiceRoll) {
        try {
            eventService.notifyLobby(
                lobbyId,
                Event(
                    type = EventType.PLAYER_ROLLED,
                    id = lobbyId,
                    message = "Player Rolled",
                    data = mapOf("DiceRoll" to diceRoll)
                )
            )
        } catch (_: Throwable) {
            // non-fatal
        }
    }
    private fun nextTurnEvent(lobbyId: Int, nextTurn: Turn?) {
        try {
            eventService.notifyLobby(
                lobbyId,
                Event(
                    type = EventType.PLAYER_FINISHED_TURN,
                    id = lobbyId,
                    message = "Player Finished Turn",
                    data = mapOf("Next Turn" to nextTurn)
                )
            )
        } catch (_: Throwable) {
            // non-fatal
        }
    }
}
