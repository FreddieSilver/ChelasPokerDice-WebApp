package chepd.http.pt.isel.chepd.http

import chepd.domain.pt.isel.chepd.domain.AuthenticatedUser
import chepd.http.model.PlayerTurn
import chepd.services.pt.isel.chepd.services.Failure
import chepd.services.pt.isel.chepd.services.Success
import pt.isel.chepd.services.turn.TurnError
import pt.isel.chepd.services.turn.TurnServices
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/matches/{matchId}/rounds/{roundId}/turns")
class TurnController(
    private val turnServices: TurnServices,
) {
    @PostMapping("/{turnId}/start")
    fun startTurn(
        @PathVariable matchId: Int,
        @PathVariable roundId: Int,
        @PathVariable turnId: Int,
        userAuthenticatedUser: AuthenticatedUser,
        playerTurn: PlayerTurn,
    ): ResponseEntity<*> {
        val actorId = userAuthenticatedUser.user.id
        return when (val res = turnServices.playerTurn(matchId, roundId, turnId, actorId, playerTurn.faces)) {
            is Success -> ResponseEntity.ok(res.value)
            is Failure ->
                when (res.value) {
                    TurnError.RoundNotFound -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Round not found")
                    TurnError.TurnNotFound -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Turn not found")
                    TurnError.UnauthorizedAction -> ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized action")
                }
        }
    }
}
