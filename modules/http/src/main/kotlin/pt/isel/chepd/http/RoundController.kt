package pt.isel.chepd.http

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.round.RoundError
import pt.isel.chepd.services.round.RoundServices

@RestController
@RequestMapping("api/matches/{matchId}/rounds")
class RoundController(
    private val roundServices: RoundServices,
) {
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
                when (res.value) {
                    RoundError.RoundNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Round not found"))

                    RoundError.NotEnoughPlayers ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Not enough players with sufficient balance to start the round"))

                    RoundError.MatchNotInParticipationState ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "Match is not in participation state"))

                    RoundError.PlayerCannotStartRound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Only the lobby owner can start rounds"))

                    RoundError.InActiveRound ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Round is not the current active round"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to create match"))
                }
        }
    }

    @PostMapping("/{roundNumber}/end")
    fun endRound(
        user: AuthenticatedUser,
        @PathVariable matchId: Int,
        @PathVariable roundNumber: Int,
    ): ResponseEntity<*> {
        return when (val res = roundServices.endRound(matchId, roundNumber, user.user.id)) {
            is Success -> ResponseEntity.status(HttpStatus.OK).body(res.value)
            is Failure ->
                when (res.value) {
                    RoundError.RoundNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Round number not found for match"))

                    RoundError.TurnNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "No turns have been played"))

                    RoundError.NoValidRolls ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "No valid dice rolls found"))

                    RoundError.PlayerStatsNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "No player records found"))

                    RoundError.CannotEndActiveRound ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "Round is still active and cannot be ended yet"))

                    RoundError.PlayerCannotEndRound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Only the lobby owner can end rounds"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to create match"))
                }
        }
    }

    @GetMapping("/{roundNumber}")
    fun getRound(
        @PathVariable roundNumber: Int,
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val res = roundServices.getRound(matchId, roundNumber, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(res.value)
            is Failure ->
                when (res.value) {
                    RoundError.RoundNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Round not found"))

                    RoundError.UserNotFound ->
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
}
