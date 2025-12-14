package pt.isel.chepd.http

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.DiceFace
import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.turn.TurnError
import pt.isel.chepd.services.turn.TurnServices

@RestController
@RequestMapping("api/matches/{matchId}/rounds/{roundNumber}/turns")
class TurnController(
    private val turnServices: TurnServices,
) {
    @PostMapping("/{turnNumber}/start")
    fun playerTurn(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
        @PathVariable turnNumber: Int,
        @RequestBody heldDice: List<DiceFace>,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val result =
            turnServices.playerTurn(
                matchId = matchId,
                roundNumber = roundNumber,
                turnNumber = turnNumber,
                matchPlayerId = user.user.id,
                heldDice = heldDice,
            )
        return when (result) {
            is Success -> ResponseEntity.status(HttpStatus.OK).body(result.value)
            is Failure ->
                when (result.value) {
                    TurnError.RoundNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Round not found"))

                    TurnError.TurnNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Turn not found"))

                    TurnError.NotPlayerTurn ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Not player's turn"))

                    TurnError.InactiveTurn ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Turn is not active"))

                    TurnError.MatchNotInActiveState ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Match is not active"))

                    TurnError.DiceNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Dice not found"))

                    TurnError.NoStartingDice ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Cannot hold dice on first roll"))

                    TurnError.NotOwnedDice ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Player does not own these dice"))

                    TurnError.TurnsExhausted ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Maximum rolls exceeded"))
                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to process turn"))
                }
        }
    }

    @GetMapping("/{turnNumber}")
    fun getTurn(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
        @PathVariable turnNumber: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val res = turnServices.getTurn(matchId, roundNumber, turnNumber, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(res.value)
            is Failure ->
                when (res.value) {
                    TurnError.TurnNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Round not found"))

                    TurnError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "User is not part of this match"))
                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to retrieve round"))
                }
        }
    }
    @GetMapping("/dice")
    fun getAllTurnDice(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val res = turnServices.getAllTurnDice(matchId, roundNumber, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(res.value)
            is Failure ->
                when (res.value) {
                    TurnError.TurnNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Turn not found"))

                    TurnError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "User is not part of this match"))
                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to retrieve turn dice"))
                }
        }
    }
}
