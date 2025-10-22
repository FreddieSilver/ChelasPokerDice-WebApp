package pt.isel.chepd.services.match

sealed class MatchError {
    data object MatchNotFound : MatchError()

    data object NotEnoughPlayers : MatchError()

    data object PlayerCannotPayAnte : MatchError()

    data object InvalidTurn : MatchError()

    data object MatchAlreadyEnded : MatchError()

    data object UnauthorizedAction : MatchError()

    data object InvalidDiceRoll : MatchError()

    data object PlayerNotInMatch : MatchError()

    data object RoundsNotFound : MatchError()

    data object PlayerStatsNotFound : MatchError()
}
