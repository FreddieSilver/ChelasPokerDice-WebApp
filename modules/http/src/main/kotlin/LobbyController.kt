package chepd.http

import chepd.domain.Lobby
import chepd.http.model.UserInput
import chepd.services.lobby.LobbyServices
import jakarta.annotation.PostConstruct
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody

class LobbyController(
    private val lobbyService: LobbyServices,
) {

    @PostMapping("/api/lobbies")
    fun createLobby(
        @RequestBody userInput: UserInput,
    ): ResponseEntity<*> {
        val res
    }
}