package pt.isel.chepd.services.round

sealed class RoundError {
    data object RoundNotFound : RoundError()

    data object UnauthorizedAction : RoundError()

    data object PlayerNotFound : RoundError()

    data object PlayerNotInMatch : RoundError()

    data object RoundAlreadyStarted : RoundError()

    data object PlayerCannotPayAnte : RoundError()

    data object NotEnoughPlayers : RoundError()

    data object TurnNotFound : RoundError()

    data object NoValidRolls : RoundError()

    data object PlayerStatsNotFound : RoundError()
}
