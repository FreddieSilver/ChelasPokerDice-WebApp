package chepd.http

import chepd.services.Failure
import chepd.services.Success
import chepd.services.match.MatchError
import chepd.services.match.MatchServices
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class MatchController (
    val matchServices : MatchServices
){
    @PostMapping("/api/match")
    fun createMatch(
        lobbyId: Int,
    ): ResponseEntity<*> {
        val result = matchServices.startMatch(lobbyId)

        return when (result) {
            is Success -> ResponseEntity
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

                    MatchError.MatchAlreadyStarted ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Match has already started")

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
                }
        }
    }

    @PutMapping("/api/match/{matchId}/{userId}")
    fun startRound(
        @PathVariable matchId: Int,
        @PathVariable userId: Int
    ): ResponseEntity<*>{
        val result = matchServices.startRound(matchId, userId)

        return when (result){
            is Success -> ResponseEntity
                .status(201)
                .header("Location","/api/match/${result.value.id}")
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
                    MatchError.MatchAlreadyStarted ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Match has already started")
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
                }
        }
    }

    


}