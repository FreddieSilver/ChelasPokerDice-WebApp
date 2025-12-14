package pt.isel.chepd.services.round

sealed class RoundError {
    data object RoundNotFound : RoundError()

    data object PlayerCannotStartRound : RoundError()

    data object MatchNotInParticipationState : RoundError()

    data object NotEnoughPlayers : RoundError()

    data object TurnNotFound : RoundError()

    data object NoValidRolls : RoundError()

    data object PlayerStatsNotFound : RoundError()

    data object CannotEndActiveRound : RoundError()

    data object InActiveRound : RoundError()

    data object PlayerCannotEndRound : RoundError()

    data object UserNotFound : RoundError()

    data object MatchNotActive : RoundError()
}
