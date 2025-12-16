package pt.isel.chepd.services.match

sealed class MatchError {
    data object MatchNotFound : MatchError()

    data object NotEnoughPlayers : MatchError()

    data object MatchAlreadyEnded : MatchError()

    data object PlayerStatsNotFound : MatchError()

    data object LobbyNotFound : MatchError()

    data object LobbyAlreadyHasMatch : MatchError()

    data object MatchHasNotFinished : MatchError()

    data object PlayerCannotStartMatch : MatchError()

    data object PlayerCannotEndMatch : MatchError()

    data object UserNotFound : MatchError()

    data object MatchNotFinished : MatchError()
}
