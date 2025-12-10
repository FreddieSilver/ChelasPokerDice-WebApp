package pt.isel.chepd.services.turn

sealed class TurnError {
    data object TurnNotFound : TurnError()

    data object RoundNotFound : TurnError()

    data object NotPlayerTurn : TurnError()

    data object InactiveTurn : TurnError()

    data object MatchNotInActiveState : TurnError()

    data object DiceNotFound : TurnError()

    data object NoStartingDice : TurnError()

    data object NotOwnedDice : TurnError()

    data object TurnsExhausted : TurnError()

    data object UserNotFound : TurnError()
}
