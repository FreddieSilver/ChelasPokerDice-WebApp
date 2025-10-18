package chepd.repositoryMem

import chepd.domain.DiceFace
import chepd.domain.DiceRoll
import chepd.domain.Turn
import chepd.repository.DiceRollRepository
import java.util.UUID

class RepositoryDiceRollInMem: DiceRollRepository {
    private val diceRolls = mutableListOf<DiceRoll>()

    override fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>
    ): DiceRoll {
        val diceRoll = DiceRoll(
            id = UUID.randomUUID(),
            turn = turn,
            rollNumber = rollNumber,
            faces = faces
        )
        diceRolls.add(diceRoll)
        return diceRoll
    }

    override fun updateDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>
    ): DiceRoll {
        val dice = diceRolls.firstOrNull { it.turn == turn && it.rollNumber == rollNumber }
        val updatedDice = dice?.copy(
            faces = faces
        ) ?: throw IllegalArgumentException("DiceRoll for turn ${turn} and roll number $rollNumber not found")
        diceRolls.remove(dice)
        diceRolls.add(updatedDice)
        return updatedDice
    }

    override fun findByTurn(turn: Turn): DiceRoll? {
        return diceRolls.firstOrNull { it.turn == turn }
    }
}