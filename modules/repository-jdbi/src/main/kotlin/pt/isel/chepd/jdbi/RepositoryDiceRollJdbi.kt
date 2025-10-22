package chepd.repositoryJdbi.pt.isel.chepd.jdbi

import chepd.domain.pt.isel.chepd.domain.DiceFace
import chepd.domain.pt.isel.chepd.domain.DiceRoll
import chepd.domain.pt.isel.chepd.domain.Turn
import pt.isel.chepd.repository.DiceRollRepository
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.mapper.DiceRollMapper
import org.jdbi.v3.core.Handle

class RepositoryDiceRollJdbi(
    private val handle: Handle,
) : DiceRollRepository {
    override fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll {
        handle.createUpdate(
            """
            INSERT INTO dbo.dice_roll (turn_id, roll_number, faces)
            VALUES (:turnId, :rollNumber, :faces)
            """.trimIndent(),
        )
            .bind("turnId", turn.turnNumber)
            .bind("rollNumber", rollNumber)
            .bind("faces", faces.joinToString(",") { it.name })
            .execute()
        return DiceRoll(
            turn = turn,
            rollNumber = rollNumber,
            faces = faces,
        )
    }

    override fun updateDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll {
        handle.createUpdate(
            """
            UPDATE dbo.dice_roll
            SET faces = :faces, roll_number = :newRollNumber
            WHERE turn_id = :turnId
            """.trimIndent(),
        )
            .bind("faces", faces.joinToString(",") { it.name })
            .bind("turnId", turn.turnNumber)
            .bind("newRollNumber", rollNumber)
            .execute()
        return DiceRoll(
            turn = turn,
            rollNumber = rollNumber,
            faces = faces,
        )
    }

    override fun findByTurn(turn: Turn): DiceRoll? {
        val result =
            handle.createQuery(
                """
                SELECT
                    dr.roll_number,
                    dr.faces,
                    t.round_id,
                    t.player_id,
                    t.turn_number
                FROM dbo.dice_roll dr
                JOIN dbo.turn t ON dr.turn_id = t.id
                WHERE turn_id = :turnId
                """.trimIndent(),
            )
                .bind("turnId", turn.turnNumber)
                .map (DiceRollMapper(handle))
                .firstOrNull()
        return result
    }
}
