package pt.isel.chepd.services.lobby

sealed class LobbyError {
    data object LobbyNotFound : LobbyError()

    data object UserAlreadyInLobby : LobbyError()

    data object LobbyFull : LobbyError()

    data object UnauthorizedAction : LobbyError()

    data object UserNotFound : LobbyError()

    data object InvalidNumberOfUsers : LobbyError()

    data object InvalidNumberOfRounds : LobbyError()

    data object InvalidAnteValue : LobbyError()

    data object LobbyHasMatch : LobbyError()

    data object UserNotInLobby : LobbyError()

    data object InsufficientBalance : LobbyError()
}
