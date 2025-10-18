package chepd.repositoryJdbi

import chepd.domain.DiceFace
import chepd.domain.DiceRoll
import chepd.domain.Turn
import chepd.repository.DiceRollRepository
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
            SET faces = :faces
            WHERE turn_id = :turnId AND roll_number = :rollNumber
            """.trimIndent(),
        )
            .bind("faces", faces.joinToString(",") { it.name })
            .bind("turnId", turn.turnNumber)
            .bind("rollNumber", rollNumber)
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
                SELECT * FROM dbo.dice_roll
                WHERE turn_id = :turnId
                """.trimIndent(),
            )
                .bind("turnId", turn.turnNumber)
                .map { rs, _ ->
                    val facesString = rs.getString("faces")
                    val faces = facesString.split(",").map { DiceFace.valueOf(it) }
                    DiceRoll(
                        turn = turn,
                        rollNumber = rs.getInt("roll_number"),
                        faces = faces,
                    )
                }
                .firstOrNull()
        return result
    }
}
