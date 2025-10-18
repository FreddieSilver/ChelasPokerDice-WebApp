package chepd.services.lobby

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.repository.LobbyRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import java.time.Clock

@Named
class LobbyServices(
    private val lobbyRepository: LobbyRepository,
    private val userRepository: UserRepository,
    private val clock: Clock,
) {
    fun createLobby(
        name: String,
        description: String,
        ownerId: Int,
        nOfUsers: Int,
        rounds: Int,
        timePerRound: Int,
    ): Either<LobbyError, Lobby> {
        if (nOfUsers !in 2..5) {
            return failure(LobbyError.InvalidNumberOfUsers)
        }
        if (rounds !in 1..10) {
            return failure(LobbyError.InvalidNumberOfRounds)
        }
        if (timePerRound !in 10..300) {
            return failure(LobbyError.InvalidTimePerRound)
        }
        val user = userRepository.findById(ownerId) ?: return failure(LobbyError.UserNotFound)
        return success(
            lobbyRepository.createLobby(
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

    fun joinLobby(
        lobbyId: Int,
        userId: Int,
    ): Either<LobbyError, Lobby> {
        val lobby = lobbyRepository.findById(lobbyId) ?: return failure(LobbyError.LobbyNotFound)
        val user = userRepository.findById(userId) ?: return failure(LobbyError.UserNotFound)
        if (lobby.players.any { it.id == userId }) {
            return failure(LobbyError.UserAlreadyInLobby)
        }
        if (lobby.players.size >= lobby.expectedUsers) {
            return failure(LobbyError.LobbyFull)
        }
        return success(
            Lobby(
                id = lobby.id,
                expectedUsers = lobby.expectedUsers,
                owner = lobby.owner,
                players = lobby.players + user,
                rounds = lobby.rounds,
                timePerRound = lobby.timePerRound,
                name = lobby.name,
                description = lobby.description,
                createdAt = lobby.createdAt,
            ),
        )
    }

    fun getLobbies(): List<Lobby> {
        return lobbyRepository.findAll()
    }

    fun deleteLobby(
        lobbyId: Int,
        owner: Int,
    ): Either<LobbyError, Unit> {
        val lobby = lobbyRepository.findById(lobbyId) ?: return failure(LobbyError.LobbyNotFound)
        if (lobby.owner.id != owner) {
            return failure(LobbyError.UnauthorizedAction)
        }
        lobbyRepository.deleteById(lobby.id)
        return success(Unit)
    }

    fun getLobby(lobbyId: Int): Either<LobbyError, Lobby> {
        val lobby = lobbyRepository.findById(lobbyId) ?: return failure(LobbyError.LobbyNotFound)
        return success(lobby)
    }
}
