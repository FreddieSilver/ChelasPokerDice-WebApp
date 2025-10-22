package pt.isel.chepd.http

import pt.isel.chepd.http.model.LobbyDeletion

import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.lobby.LobbyError
import pt.isel.chepd.services.lobby.LobbyServices
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.http.model.LobbyInput

@RestController
class LobbyController(
    val lobbyServices: LobbyServices,
) {
    @PostMapping("api/lobbies")
    fun createLobby(
        user: AuthenticatedUser,
        @RequestBody lobbyIn: LobbyInput,
    ): ResponseEntity<*> {
        val result =
            lobbyServices.createLobby(
                name = lobbyIn.name,
                description = lobbyIn.description,
                ownerId = user.user.id,
                nOfUsers = lobbyIn.expectedUsers,
                rounds = lobbyIn.rounds,
                timePerRound = lobbyIn.timePerRound,
            )
        return when (result) {
            is Success ->
                ResponseEntity
                    .status(201)
                    .header("Location", "/api/lobbies/${result.value.id}")
                    .body(result.value)

            is Failure ->
                when (result.value) {
                    LobbyError.InvalidNumberOfUsers ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Number of users must be between 2 and 6")

                    LobbyError.InvalidNumberOfRounds ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Number of rounds must be between 1 and 10")

                    LobbyError.InvalidTimePerRound ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Time per round must be between 10 and 300 seconds")

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("User not found")

                    LobbyError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Lobby not found")

                    LobbyError.LobbyFull ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("Lobby is full")

                    LobbyError.UnauthorizedAction ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body("Unauthorized action")

                    LobbyError.UserAlreadyInLobby ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("User already in lobby")
                }
        }
    }

    @DeleteMapping("api/lobbies/delete/{lobbyId}")
    fun deleteLobby(
        user:AuthenticatedUser,
        @PathVariable lobbyId: Int
    ): ResponseEntity<*> {
        when (val result = lobbyServices.deleteLobby(lobbyId, user.user.id)) {
            is Success -> return ResponseEntity.noContent().build<Unit>()
            is Failure ->
                return when (result.value) {
                    LobbyError.InvalidNumberOfUsers ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Number of users must be between 2 and 6")

                    LobbyError.InvalidNumberOfRounds ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Number of rounds must be between 1 and 10")

                    LobbyError.InvalidTimePerRound ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Time per round must be between 10 and 300 seconds")

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("User not found")

                    LobbyError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Lobby not found")

                    LobbyError.LobbyFull ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("Lobby is full")

                    LobbyError.UnauthorizedAction ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body("Unauthorized action")

                    LobbyError.UserAlreadyInLobby ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("User already in lobby")
                }
        }
    }

    @GetMapping("api/lobbies")
    fun getLobbies(): ResponseEntity<*> {
        val lobbies = lobbyServices.getLobbies()
        return ResponseEntity.ok(lobbies)
    }

    @GetMapping("api/lobbies/{lobbyId}")
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> =
        when (val lobby = lobbyServices.getLobby(lobbyId)) {
            is Success -> ResponseEntity.ok(lobby.value)
            is Failure -> ResponseEntity.notFound().build<Unit>()
        }

    @PutMapping("api/lobbies/{lobbyId}")
    fun joinLobby(
        user: AuthenticatedUser,
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        return when (val result = lobbyServices.joinLobby(lobbyId, user.user.id)) {
            is Success -> ResponseEntity.ok(result.value)
            is Failure ->
                when (result.value) {
                    LobbyError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("Lobby not found")

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body("User not found")

                    LobbyError.UserAlreadyInLobby ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("User already in lobby")

                    LobbyError.LobbyFull ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body("Lobby is full")

                    else ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body("Bad request")
                }
        }
    }
}
