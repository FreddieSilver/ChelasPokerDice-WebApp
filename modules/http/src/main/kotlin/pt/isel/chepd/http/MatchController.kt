package pt.isel.chepd.http

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.match.MatchError
import pt.isel.chepd.services.match.MatchServices

@RestController
class MatchController(
    val matchServices: MatchServices,
) {
    @PostMapping("/api/{lobbyId}/match")
    fun createMatch(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val result = matchServices.startMatch(lobbyId, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(201)
                    .header("Location", "/api/match/${result.value.id}")
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "This lobby id does not exist or can't be found"))

                    MatchError.NotEnoughPlayers ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Not enough players to start the match"))

                    MatchError.PlayerCannotStartMatch ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Only the lobby owner can start the match"))

                    MatchError.LobbyAlreadyHasMatch ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "The match for this lobby already exists"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to create match"))
                }
        }
    }

    @PostMapping("/api/match/{matchId}/end")
    fun endMatch(
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val result = matchServices.endMatch(matchId, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(200)
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.MatchNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Match not found"))

                    MatchError.MatchAlreadyEnded ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Match has already ended"))

                    MatchError.MatchHasNotFinished ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Match has not finished yet"))

                    MatchError.PlayerCannotEndMatch ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Only the lobby owner can end the match"))

                    MatchError.PlayerStatsNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Player statistics not found"))
                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to end match"))
                }
        }
    }

    @GetMapping("/api/match/{matchId}")
    fun getMatch(
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val result = matchServices.getMatch(matchId, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(200)
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.MatchNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Match not found"))

                    MatchError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "User is not part of this match"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to retrieve match information"))
                }
        }
    }

    @GetMapping("/api/match/{matchId}/result" )
    fun getMatchResult(
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        return when (val result = matchServices.getMatchResult(matchId, user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(200)
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    MatchError.MatchNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Match not found"))

                    MatchError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "User is not part of this match"))

                    MatchError.MatchNotFinished ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Match has not finished yet"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Unable to retrieve match result"))
                }
        }
    }
}
