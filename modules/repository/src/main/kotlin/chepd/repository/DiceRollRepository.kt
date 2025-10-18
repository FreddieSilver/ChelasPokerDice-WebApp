package chepd.repository

import chepd.domain.DiceFace
import chepd.domain.DiceRoll
import chepd.domain.Turn

interface DiceRollRepository {
    fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll

    fun updateDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll

    fun findByTurn(turn: Turn): DiceRoll?
}
