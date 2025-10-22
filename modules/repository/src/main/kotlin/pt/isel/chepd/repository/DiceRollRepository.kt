package pt.isel.chepd.repository

import chepd.domain.pt.isel.chepd.domain.DiceFace
import chepd.domain.pt.isel.chepd.domain.DiceRoll
import chepd.domain.pt.isel.chepd.domain.Turn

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
