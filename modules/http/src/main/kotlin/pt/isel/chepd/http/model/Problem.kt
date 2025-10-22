package pt.isel.chepd.http.model

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.net.URI

private const val MEDIA_TYPE = "application/problem+json"
private const val PROBLEM_URI_PATH =
    "https://github.com/isel-leic-daw/s2526i-51d-52d-public/tree/main/docs/problems"

sealed class Problem(
    typeUri: URI,
) {
    @Suppress("unused")
    val type = typeUri.toString()
    val title = typeUri.toString().split("/").last()

    fun response(status: HttpStatus): ResponseEntity<Any> =
        ResponseEntity
            .status(status)
            .header("Content-Type", MEDIA_TYPE)
            .body(this)

    data object EmailAlreadyInUse : Problem(URI("$PROBLEM_URI_PATH/email-already-in-use"))

    data object InvalidNumberOfUsers : Problem(URI("$PROBLEM_URI_PATH/invalid-number-of-users"))

    data object InvalidNumberOfRounds : Problem(URI("$PROBLEM_URI_PATH/invalid-number-of-rounds"))

    data object InvalidTimePerRound : Problem(URI("$PROBLEM_URI_PATH/invalid-time-per-round"))

    data object LobbyNotFound : Problem(URI("$PROBLEM_URI_PATH/lobby-not-found"))

    data object UserIsAlreadyParticipantInTimeSlot :
        Problem(URI("$PROBLEM_URI_PATH/user-is-already-participant-in-time-slot"))

    data object InsecurePassword : Problem(URI("$PROBLEM_URI_PATH/insecure-password"))

    data object UserOrPasswordAreInvalid : Problem(URI("$PROBLEM_URI_PATH/user-or-password-are-invalid"))

    data object UserNotFound : Problem(URI("$PROBLEM_URI_PATH/user-not-found"))

    data object LobbyFull : Problem(URI("$PROBLEM_URI_PATH/lobby-full"))

    data object MatchAlreadyStarted : Problem(URI("$PROBLEM_URI_PATH/match-already-started"))

    data object UnauthorizedAction : Problem(URI("$PROBLEM_URI_PATH/unauthorized-action"))

    data object UserAlreadyInLobby : Problem(URI("$PROBLEM_URI_PATH/user-already-in-lobby"))
}
