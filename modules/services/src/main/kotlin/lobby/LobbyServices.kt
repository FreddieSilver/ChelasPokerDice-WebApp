package chepd.services.lobby

import chepd.domain.Description
import chepd.domain.Lobby
import chepd.domain.Name
import chepd.repository.TransactionManager
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import java.time.Clock

@Named
class LobbyServices(
    private val trxManager : TransactionManager,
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
            success(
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
    }

    fun getLobbies(): List<Lobby> {
        return trxManager.run {
            repoLobbies.findAll()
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
