package pt.isel.chepd.services.turn


import chepd.domain.pt.isel.chepd.domain.DiceFace
import chepd.domain.pt.isel.chepd.domain.Status
import chepd.domain.pt.isel.chepd.domain.Turn
import chepd.services.pt.isel.chepd.services.Either
import chepd.services.pt.isel.chepd.services.failure
import chepd.services.pt.isel.chepd.services.success
import jakarta.inject.Named
import pt.isel.chepd.repository.TransactionManager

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

            turn.player.id == matchPlayerId || return@run failure(TurnError.UnauthorizedAction)
            round.currentTurn == turnNumber || return@run failure(TurnError.UnauthorizedAction)
            round.match.status == Status.ACTIVE || return@run failure(TurnError.UnauthorizedAction)
            val diceRoll = repoDiceRolls.findByTurn(turn) ?: return@run failure(TurnError.UnauthorizedAction)
            val currentRollNumber = diceRoll.rollNumber

            var updatedRound = round
            when (currentRollNumber) {
                1 -> {
                    if (heldDice.isNotEmpty()) return@run failure(TurnError.UnauthorizedAction)
                    val newDiceRoll = diceRoll.roll()
                    repoDiceRolls.updateDiceRoll(
                        turn = turn,
                        rollNumber = newDiceRoll.rollNumber,
                        faces = newDiceRoll.faces
                    )
                }

                2, 3 -> {
                    val available = diceRoll.faces
                    if (heldDice.any { it !in available }) return@run failure(TurnError.UnauthorizedAction)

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

                else -> return@run failure(TurnError.UnauthorizedAction)
            }
            val updatedTurn = repoTurns.findByRound(updatedRound, updatedRound.currentTurn) ?: return@run failure(
                TurnError.TurnNotFound
            )
            success(updatedTurn)
        }
    }
}
