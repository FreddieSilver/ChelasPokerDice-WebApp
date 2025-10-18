package chepd.services.turn

import chepd.domain.DiceFace
import chepd.domain.Status
import chepd.domain.Turn
import chepd.repository.DiceRollRepository
import chepd.repository.RoundRepository
import chepd.repository.TurnRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named

@Named
class TurnServices(
    private val turnRepository: TurnRepository,
    private val roundRepository: RoundRepository,
    private val diceRollRoundRepository: DiceRollRepository,
) {
    fun playerTurn(
        matchId: Int,
        roundNumber: Int,
        turnNumber: Int,
        matchPlayerId: Int,
        heldDice: List<DiceFace>,
    ): Either<TurnError, Turn> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(TurnError.RoundNotFound)
        val turn = turnRepository.findByRound(round, turnNumber) ?: return failure(TurnError.TurnNotFound)

        turn.player.id == matchPlayerId || return failure(TurnError.UnauthorizedAction)
        round.currentTurn == turnNumber || return failure(TurnError.UnauthorizedAction)
        round.match.status == Status.ACTIVE || return failure(TurnError.UnauthorizedAction)

        val diceRoll = turnRepository.findCurrentDiceRoll(turn) ?: return failure(TurnError.UnauthorizedAction)
        val currentRollNumber = diceRoll.rollNumber

        // helper to roll N random dice
        fun rollN(n: Int): List<DiceFace> = List(n) { DiceFace.entries.toTypedArray().random() }
        var updatedRound = round
        when (currentRollNumber) {
            1 -> {
                if (heldDice.isNotEmpty()) return failure(TurnError.UnauthorizedAction)
                val newFaces = rollN(5)
                diceRollRoundRepository.updateDiceRoll(turn = turn, rollNumber = currentRollNumber + 1, faces = newFaces)
            }
            2, 3 -> {
                val available = diceRoll.faces
                if (heldDice.any { it !in available }) return failure(TurnError.UnauthorizedAction)

                val toRoll = 5 - heldDice.size
                val newFaces = heldDice + rollN(toRoll)
                diceRollRoundRepository.updateDiceRoll(turn = turn, rollNumber = currentRollNumber + 1, faces = newFaces)

                if (currentRollNumber == 3) {
                    updatedRound = round.copy(currentTurn = round.currentTurn + 1)
                    roundRepository.updateRound(round = updatedRound)
                }
            }
            else -> return failure(TurnError.UnauthorizedAction)
        }
        val updatedTurn = turnRepository.findByRound(updatedRound, updatedRound.currentTurn) ?: return failure(TurnError.TurnNotFound)
        return success(updatedTurn)
    }
}
