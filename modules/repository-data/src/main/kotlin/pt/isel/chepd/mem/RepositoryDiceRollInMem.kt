package pt.isel.chepd.mem


import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.DiceRoll
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.repository.DiceRollRepository

class RepositoryDiceRollInMem : DiceRollRepository {
    private val diceRolls = mutableListOf<DiceRoll>()
    private var nextId = 1

    override fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll {
        val diceRoll =
            DiceRoll(
                id = nextId++,
                turn = turn,
                rollNumber = rollNumber,
                faces = faces,
            )
        diceRolls.add(diceRoll)
        return diceRoll
    }

    override fun updateDiceRoll(
        diceRoll: DiceRoll
    ): DiceRoll {
        diceRolls.removeIf { it.id == diceRoll.id }
        diceRolls.add(diceRoll)
        return diceRoll
    }

    override fun findByTurn(turn: Turn): DiceRoll? {
        return diceRolls.firstOrNull { it.turn.id == turn.id }
    }
}
