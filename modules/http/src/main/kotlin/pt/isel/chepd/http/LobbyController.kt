package pt.isel.chepd.http

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.http.model.LobbyInput
import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.event.EventNotificationsService
import pt.isel.chepd.services.lobby.LobbyError
import pt.isel.chepd.services.lobby.LobbyServices

@RestController
class LobbyController(
    val lobbyServices: LobbyServices,
    val eventService: EventNotificationsService,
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
                            .body(mapOf("title" to "Number of users must be between 2 and 6"))

                    LobbyError.InvalidNumberOfRounds ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Number of rounds must be between 1 and 10"))

                    LobbyError.InvalidTimePerRound ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "Time per round must be between 10 and 300 seconds"))

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "User not found"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't create lobby"))
                }
        }
    }

    @DeleteMapping("api/lobbies/delete/{lobbyId}")
    fun deleteLobby(
        user: AuthenticatedUser,
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        return when (val result = lobbyServices.deleteLobby(lobbyId, user.user.id)) {
            is Success -> return ResponseEntity.noContent().build<Unit>()
            is Failure ->
                when (result.value) {
                    LobbyError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Lobby not found"))

                    LobbyError.UnauthorizedAction ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Unauthorized action"))

                    LobbyError.LobbyHasMatch ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "Lobby has an ongoing match"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't delete lobby"))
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
                            .body(mapOf("title" to "Lobby not found"))

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "User not found"))

                    LobbyError.UserAlreadyInLobby ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "User already in lobby"))

                    LobbyError.LobbyFull ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "Lobby is full"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't join lobby"))
                }
        }
    }

    @PatchMapping("api/lobbies/{lobbyId}/leave")
    fun leaveLobby(
        user: AuthenticatedUser,
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        return when (val result = lobbyServices.leaveLobby(lobbyId, user.user.id)) {
            is Success -> ResponseEntity.ok(result.value)
            is Failure ->
                when (result.value) {
                    LobbyError.LobbyNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "Lobby not found"))

                    LobbyError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "User not found"))

                    LobbyError.UserNotInLobby ->
                        ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(mapOf("title" to "User is not in the lobby"))

                    LobbyError.UnauthorizedAction ->
                        ResponseEntity
                            .status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("title" to "Owner cannot leave the lobby; delete the lobby instead"))

                    else ->
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't leave lobby"))
                }
        }
    }

    @GetMapping("api/lobbies/{lobbyId}/events", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun subscribeLobbyEvents(
        user: AuthenticatedUser,
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        // ensure lobby exists
        val lobbyResult = lobbyServices.getLobby(lobbyId)
        if (lobbyResult !is Success) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("title" to "Lobby not found"))
        }
        val emitter = SseEmitter(Long.MAX_VALUE)
        eventService.subscribe(user.user.id, lobbyId, emitter)
        return ResponseEntity.ok().body(emitter)
    }
}
