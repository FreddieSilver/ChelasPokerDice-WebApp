package pt.isel.chepd.services.turn


import jakarta.inject.Named
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.Round
import pt.isel.chepd.domain.Status
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success

@Named
class TurnServices(
    private val trxManager: TransactionManager
) {
    fun playerTurn(
        matchId: Int,
        roundNumber: Int,
        turnNumber: Int,
        matchPlayerId: Int,
        heldDice: List<DiceFace>,
    ): Either<TurnError, Turn> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run failure(TurnError.RoundNotFound)
            val turn = repoTurns.findByRound(round, turnNumber) ?: return@run failure(TurnError.TurnNotFound)

            println(turn.player.id)
            println(matchPlayerId)
            println(round.match.status)

            turn.player.id == matchPlayerId || return@run failure(TurnError.NotPlayerTurn)
            round.currentTurn == turnNumber || return@run failure(TurnError.InactiveTurn)
            round.match.status == Status.ACTIVE || return@run failure(TurnError.MatchNotInActiveState)
            val diceRoll = repoDiceRolls.findByTurn(turn) ?: return@run failure(TurnError.DiceNotFound)
            val currentRollNumber = diceRoll.rollNumber

            var updatedRound: Round
            when (currentRollNumber) {
                1 -> {
                    if (heldDice.isNotEmpty()) return@run failure(TurnError.NoStartingDice)
                    val newDiceRoll = diceRoll.roll()
                    repoDiceRolls.updateDiceRoll(
                        turn = turn,
                        rollNumber = newDiceRoll.rollNumber,
                        faces = newDiceRoll.faces
                    )
                }

                2, 3 -> {
                    val available = diceRoll.faces
                    if (heldDice.any { it !in available }) return@run failure(TurnError.NotOwnedDice)

                    val newDiceRoll = diceRoll.roll(heldDice)
                    repoDiceRolls.updateDiceRoll(
                        turn = turn,
                        rollNumber = newDiceRoll.rollNumber,
                        faces = newDiceRoll.faces
                    )

                    if (currentRollNumber == 3) {
                        updatedRound = round.copy(currentTurn = round.currentTurn + 1)
                        repoRounds.updateRound(round = updatedRound)
                    }
                }

                else -> return@run failure(TurnError.TurnsExhausted)
            }
            // fetch the final turn once and return it
            val finalTurn = repoTurns.findByRound(round, turnNumber) ?: return@run failure(TurnError.TurnNotFound)
            success(finalTurn)
        }
    }
}
