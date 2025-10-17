package chepd.services.match

sealed class MatchError {
    data object MatchNotFound : MatchError()
    data object NotEnoughPlayers : MatchError()
    data object PlayerCannotPayAnte : MatchError()
    data object InvalidTurn : MatchError()
    data object RoundAlreadyStarted : MatchError()
    data object MatchAlreadyEnded : MatchError()
    data object UnauthorizedAction : MatchError()
    data object InvalidDiceRoll : MatchError()
    data object PlayerNotInMatch : MatchError()
    data object RoundNotFound : MatchError()
    data object TurnNotFound : MatchError()
}