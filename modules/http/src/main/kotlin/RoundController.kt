package chepd.http

import chepd.domain.AuthenticatedUser
import chepd.services.Failure
import chepd.services.Success
import chepd.services.round.RoundError
import chepd.services.round.RoundServices
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/matches/{matchId}/rounds")
class RoundController(
    private val roundServices: RoundServices,
) {
    @PostMapping("/{roundNumber}/ante")
    fun payAnte(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
        userAuthenticatedUser: AuthenticatedUser,
    ): ResponseEntity<*> {
        val actorId = userAuthenticatedUser.user.id
        return when (val res = roundServices.payAnte(matchId, roundNumber, actorId)) {
            is Success -> ResponseEntity.status(HttpStatus.OK).body(res.value)
            is Failure ->
                mapError(res.value)
        }
    }

    @PostMapping("/{roundNumber}/start")
    fun startRound(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
        userAuthenticatedUser: AuthenticatedUser,
    ): ResponseEntity<*> {
        val actorId = userAuthenticatedUser.user.id
        return when (val res = roundServices.startRound(matchId, roundNumber, actorId)) {
            is Success -> ResponseEntity.status(HttpStatus.OK).body(res.value)
            is Failure ->
                mapError(res.value)
        }
    }

    @PostMapping("/{roundNumber}/end")
    fun endRound(
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
    ): ResponseEntity<*> {
        return when (val res = roundServices.endRound(matchId, roundNumber)) {
            is Success -> ResponseEntity.status(HttpStatus.OK).body(res.value)
            is Failure ->
                mapError(res.value)
        }
    }

    private fun mapError(err: RoundError): ResponseEntity<*> {
        val base =
            mapOf(
                "error" to err::class.simpleName,
            )

        return when (err) {
            is RoundError.RoundNotFound ->
                ResponseEntity.status(HttpStatus.NOT_FOUND).body(base + ("message" to "Round not found"))

            is RoundError.PlayerNotFound ->
                ResponseEntity.status(HttpStatus.NOT_FOUND).body(base + ("message" to "Player not found"))

            is RoundError.UnauthorizedAction ->
                ResponseEntity.status(HttpStatus.FORBIDDEN).body(base + ("message" to "Action not allowed for this user"))

            is RoundError.PlayerNotInMatch ->
                ResponseEntity.status(HttpStatus.FORBIDDEN).body(base + ("message" to "Player is not part of this match"))

            is RoundError.RoundAlreadyStarted ->
                ResponseEntity.status(HttpStatus.BAD_REQUEST).body(base + ("message" to "Round has already started"))

            is RoundError.PlayerCannotPayAnte ->
                ResponseEntity.status(
                    HttpStatus.BAD_REQUEST,
                ).body(base + ("message" to "Player does not have enough balance to pay the ante"))

            is RoundError.NotEnoughPlayers ->
                ResponseEntity.status(HttpStatus.BAD_REQUEST).body(base + ("message" to "Not enough players to start the round"))

            is RoundError.TurnNotFound ->
                ResponseEntity.status(HttpStatus.NOT_FOUND).body(base + ("message" to "No turns found for this round"))

            is RoundError.NoValidRolls ->
                ResponseEntity.status(HttpStatus.BAD_REQUEST).body(base + ("message" to "No valid dice rolls to determine a winner"))

            is RoundError.PlayerStatsNotFound ->
                ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                ).body(base + ("message" to "Player statistics missing; cannot finalize round"))
        }
    }
}
