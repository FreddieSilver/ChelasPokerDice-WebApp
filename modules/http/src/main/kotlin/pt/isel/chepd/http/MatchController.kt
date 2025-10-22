package pt.isel.chepd.http

import chepd.services.pt.isel.chepd.services.Failure
import chepd.services.pt.isel.chepd.services.Success
import pt.isel.chepd.services.match.MatchError
import pt.isel.chepd.services.match.MatchServices
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class MatchController(
    val matchServices: MatchServices,
) {
    @PostMapping("/api/match")
    fun createMatch(lobbyId: Int): ResponseEntity<*> {
        val result = matchServices.startMatch(lobbyId)

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(201)
                    .header("Location", "/api/match/${result.value.id}")
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.MatchNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Match not found")

                    MatchError.NotEnoughPlayers ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Not enough players to start the match")

                    MatchError.PlayerNotInMatch ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Player not in match")

                    MatchError.PlayerCannotPayAnte ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Player cannot pay ante")

                    MatchError.MatchAlreadyEnded ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Match has already ended")

                    MatchError.InvalidTurn ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Invalid turn")

                    MatchError.UnauthorizedAction ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("Unauthorized action")

                    MatchError.InvalidDiceRoll ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Invalid dice roll")

                    MatchError.PlayerStatsNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Player stats not found")
                    MatchError.RoundsNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Rounds not found")
                }
        }
    }

    @PostMapping("/api/match/end")
    fun endMatch(matchId: Int): ResponseEntity<*> {
        val result = matchServices.endMatch(matchId)
        return when (result) {
            is Success ->
                ResponseEntity
                    .status(200)
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.MatchNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Match not found")

                    MatchError.MatchAlreadyEnded ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Match has already ended")

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Unable to end match")
                }
        }
    }
}
