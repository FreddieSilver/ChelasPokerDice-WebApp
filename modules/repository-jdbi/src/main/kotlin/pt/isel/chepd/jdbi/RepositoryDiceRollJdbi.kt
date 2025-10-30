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
        val id = handle.createUpdate(
            """
            INSERT INTO dbo.dice_roll (turn_id, roll_number, faces)
            VALUES (:turnId, :rollNumber, :faces)
            """.trimIndent(),
        )
            .bind("turnId", turn.turnNumber)
            .bind("rollNumber", rollNumber)
            .bind("faces", faces.joinToString(",") { it.name })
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

    override fun updateDiceRoll(
        diceRoll: DiceRoll,
    ): DiceRoll {
        handle.createUpdate(
            """
            UPDATE dbo.dice_roll
            SET faces = :faces, roll_number = :newRollNumber
            WHERE turn_id = :turnId
            """.trimIndent(),
        )
            .bind("faces", diceRoll.faces.joinToString(",") { it.name })
            .bind("turnId", diceRoll.turn.turnNumber)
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
