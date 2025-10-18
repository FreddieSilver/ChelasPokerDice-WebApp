package chepd.repositoryJdbi

import chepd.domain.DiceFace
import chepd.domain.DiceRoll
import chepd.domain.Turn
import chepd.repository.DiceRollRepository
import org.jdbi.v3.core.Handle

class RepositoryDiceRollJdbi (
    private val handle: Handle
): DiceRollRepository {
    override fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>
    ): DiceRoll {
        return handle.createUpdate("""
            INSERT INTO dice_roll (turn_id, roll_number, faces)
            VALUES (:turnId, :rollNumber, :faces)
        """.trimIndent())
            .bind("turnId", turn.id)
            .bind("rollNumber", rollNumber)
            .bind("faces", faces.joinToString(",") { it.name })
            .execute()

    }

    override fun updateDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>
    ): DiceRoll {
        TODO("Not yet implemented")
    }

    override fun findByTurn(turn: Turn): DiceRoll? {
        TODO("Not yet implemented")
    }
}