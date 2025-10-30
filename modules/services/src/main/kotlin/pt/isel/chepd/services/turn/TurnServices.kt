package pt.isel.chepd.services.turn


import jakarta.inject.Named
import pt.isel.chepd.domain.*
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
            when (currentRollNumber) {
                1 -> {
                    if (heldDice.isNotEmpty()) return@run failure(TurnError.NoStartingDice)
                    newDiceRoll = diceRoll.roll()
                    repoDiceRolls.updateDiceRoll(newDiceRoll)
                }

                2, 3 -> {
                    val available = diceRoll.faces
                    if (heldDice.any { it !in available }) return@run failure(TurnError.NotOwnedDice)

                    newDiceRoll = diceRoll.roll(heldDice)
                    repoDiceRolls.updateDiceRoll(newDiceRoll)

                    if (currentRollNumber == 3) {
                        val nextPlayer = getNextPlayer(round.roundPlayers, turn.player)
                        if (nextPlayer.id != turn.player.id) {
                            repoTurns.updateTurn(turn.copy(player = nextPlayer))
                            val updatedRound = round.copy(currentTurn = round.currentTurn + 1)
                            repoRounds.updateRound(round = updatedRound)
                        }
                        val updatedRound = round.copy()
                    }
                }

                else -> return@run failure(TurnError.TurnsExhausted)
            }
            success(newDiceRoll)
        }
    }
    fun getTurns(matchId : Int, roundNumber: Int): List<Turn> {
        return trxManager.run {
            val round = repoRounds.findByMatch(matchId, roundNumber) ?: return@run emptyList()
            repoTurns.findAllByRound(round)
        }
    }

    private fun getNextPlayer(roundPlayers: List<User>, currentUser: User): User {
        val idx = roundPlayers.indexOfFirst { it.id == currentUser.id }
        return roundPlayers[(idx + 1) % roundPlayers.size]
    }
}
