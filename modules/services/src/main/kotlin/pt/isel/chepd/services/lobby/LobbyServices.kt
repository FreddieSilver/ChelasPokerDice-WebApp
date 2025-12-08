package pt.isel.chepd.services.lobby

import jakarta.inject.Named
import pt.isel.chepd.domain.Description
import pt.isel.chepd.domain.Lobby
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.Status
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.event.Event
import pt.isel.chepd.services.event.EventNotificationsService
import pt.isel.chepd.services.event.EventType
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success
import java.time.Clock

@Named
class LobbyServices(
    private val trxManager : TransactionManager,
    private val eventService: EventNotificationsService
) {
    private val clock: Clock = Clock.systemUTC()
    fun createLobby(
        name: String,
        description: String,
        ownerId: Int,
        nOfUsers: Int,
        rounds: Int,
        timePerRound: Int,
    ): Either<LobbyError, Lobby> {
        return trxManager.run {
            if (nOfUsers !in 2..5) {
                return@run failure(LobbyError.InvalidNumberOfUsers)
            }
            if (rounds !in 1..10) {
                return@run failure(LobbyError.InvalidNumberOfRounds)
            }
            if (timePerRound !in 10..300) {
                return@run failure(LobbyError.InvalidTimePerRound)
            }
            val user = repoUsers.findById(ownerId) ?: return@run failure(LobbyError.UserNotFound)
            success(
                repoLobbies.createLobby(
                    name = Name(name),
                    description = Description(description),
                    owner = user,
                    expectedUsers = nOfUsers,
                    rounds = rounds,
                    timePerRound = timePerRound,
                    createdAt = clock.instant(),
                ),
            )
        }
    }

    fun joinLobby(
        lobbyId: Int,
        userId: Int,
    ): Either<LobbyError, Lobby> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(LobbyError.LobbyNotFound)
            val user = repoUsers.findById(userId) ?: return@run failure(LobbyError.UserNotFound)
            if (lobby.players.any { it.id == userId }) {
                return@run failure(LobbyError.UserAlreadyInLobby)
            }
            if (lobby.players.size >= lobby.expectedUsers) {
                return@run failure(LobbyError.LobbyFull)
            }
            val updated = lobby.copy(players = lobby.players + user)
            repoLobbies.update(updated)

            // Notify listeners that a player joined
            try {
                eventService.notifyLobby(
                    lobbyId,
                    Event(
                        type = EventType.PLAYER_JOINED,
                        id = lobbyId,
                        message = "Player joined",
                        data = mapOf("player" to user)
                    )
                )
            } catch (_: Throwable) {
                // non-fatal
            }

            success(updated)
        }
    }

    // new: allow a user to leave a lobby
    fun leaveLobby(
        lobbyId: Int,
        userId: Int,
    ): Either<LobbyError, Lobby> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(LobbyError.LobbyNotFound)
            val user = repoUsers.findById(userId) ?: return@run failure(LobbyError.UserNotFound)

            // owner cannot "leave" the lobby; they must delete it instead
            if (lobby.owner.id == userId) {
                return@run failure(LobbyError.UnauthorizedAction)
            }

            if (lobby.players.none { it.id == userId }) {
                return@run failure(LobbyError.UserNotInLobby)
            }

            val updated = lobby.copy(players = lobby.players.filter { it.id != userId })
            repoLobbies.update(updated)

            // Notify listeners that a player left
            try {
                eventService.notifyLobby(
                    lobbyId,
                    Event(
                        type = EventType.PLAYER_LEFT,
                        id = lobbyId,
                        message = "Player left",
                        data = mapOf("player" to user)
                    )
                )
                eventService.removeUserConnection(userId, lobbyId)
            } catch (_: Throwable) {
                // non-fatal
            }

            success(updated)
        }
    }

    fun getLobbies(): List<Lobby> {
        return trxManager.run {
             repoLobbies.findAll().filter { lobby -> lobby.players.size < lobby.expectedUsers }
        }
    }

    fun deleteLobby(
        lobbyId: Int,
        owner: Int,
    ): Either<LobbyError, Unit> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(LobbyError.LobbyNotFound)
            if (lobby.owner.id != owner) {
                return@run failure(LobbyError.UnauthorizedAction)
            }
            val match = repoMatches.findByLobbyId(lobbyId)
            if (match != null && match.status != Status.CLOSED) {
                return@run failure(LobbyError.LobbyHasMatch)
            }

            // Notify remaining users that the lobby is closed (players left)
            try {
                eventService.notifyLobby(
                    lobbyId,
                    Event(
                        type = EventType.LOBBY_DELETED,
                        id = lobbyId,
                        message = "Lobby closed",
                        data = mapOf("lobbyClosed" to true)
                    )
                )
                eventService.closeMatchConnections(lobbyId)
            } catch (_: Throwable) {
                // swallow
            }
            repoLobbies.deleteById(lobby.id)
            success(Unit)
        }
    }

    fun getLobby(lobbyId: Int): Either<LobbyError, Lobby> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(LobbyError.LobbyNotFound)
            success(lobby)
        }
    }
}
