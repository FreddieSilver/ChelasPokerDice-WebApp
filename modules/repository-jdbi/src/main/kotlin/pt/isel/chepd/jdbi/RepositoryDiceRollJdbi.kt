package pt.isel.chepd.jdbi

import org.jdbi.v3.core.Handle
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.domain.DiceRoll
import pt.isel.chepd.domain.Turn
import pt.isel.chepd.jdbi.mapper.DiceRollMapper
import pt.isel.chepd.repository.DiceRollRepository

class RepositoryDiceRollJdbi(
    private val handle: Handle,
) : DiceRollRepository {
    override fun createDiceRoll(
        turn: Turn,
        rollNumber: Int,
        faces: List<DiceFace>,
    ): DiceRoll {
        val facesArray = handle.connection.createArrayOf("text", faces.map { it.name }.toTypedArray())
        val id =
            handle.createUpdate(
                """
                INSERT INTO dbo.dice_rolls (turn_id, roll_number, faces)
                VALUES (:turnId, :rollNumber, :faces)
                """.trimIndent(),
            )
                .bind("turnId", turn.id)
                .bind("rollNumber", rollNumber)
                .bindBySqlType("faces", facesArray, java.sql.Types.ARRAY)
                .executeAndReturnGeneratedKeys()
                .mapTo(Int::class.java)
                .one()
        return DiceRoll(
            id = id,
            turn = turn,
            rollNumber = rollNumber,
            faces = faces,
        )
    }

    override fun updateDiceRoll(diceRoll: DiceRoll): DiceRoll {
        val facesArray = handle.connection.createArrayOf("text", diceRoll.faces.map { it.name }.toTypedArray())
        handle.createUpdate(
            """
            UPDATE dbo.dice_rolls
            SET faces = :faces, roll_number = :newRollNumber
            WHERE turn_id = :turnId
            """.trimIndent(),
        )
            .bindBySqlType("faces", facesArray, java.sql.Types.ARRAY)
            .bind("turnId", diceRoll.turn.id)
            .bind("newRollNumber", diceRoll.rollNumber)
            .execute()
        return DiceRoll(
            id = diceRoll.id,
            turn = diceRoll.turn,
            rollNumber = diceRoll.rollNumber,
            faces = diceRoll.faces,
        )
    }

    override fun findByTurn(turn: Turn): DiceRoll? {
        val result =
            handle.createQuery(
                """
                SELECT
                    dr.id,
                    dr.roll_number,
                    dr.faces,
                    t.round_id,
                    t.player_id,
                    t.turn_number
                    FROM dbo.dice_rolls dr
                    JOIN dbo.turns t ON dr.turn_id = t.id
                    WHERE dr.turn_id = :turnId
                """.trimIndent(),
            )
                .bind("turnId", turn.id)
                .map(DiceRollMapper(handle))
                .firstOrNull()
        return result
    }
}
