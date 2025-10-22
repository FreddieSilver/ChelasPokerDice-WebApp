package pt.isel.chepd.services.turn

sealed class TurnError {
    data object TurnNotFound : TurnError()

    data object UnauthorizedAction : TurnError()

    data object RoundNotFound : TurnError()
}
