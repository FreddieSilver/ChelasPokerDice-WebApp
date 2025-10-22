package pt.isel.chepd.repository

interface Transaction {
    val repoLobbies: LobbyRepository
    val repoUsers: UserRepository
    val repoMatches: MatchRepository
    val repoTurns: TurnRepository
    val repoRounds: RoundRepository
    val repoDiceRolls: DiceRollRepository

    fun rollback()
}
