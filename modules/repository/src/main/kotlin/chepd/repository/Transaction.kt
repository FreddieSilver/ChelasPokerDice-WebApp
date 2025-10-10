package chepd.repository


interface Transaction {
    val repoLobbies: LobbyRepository
    val repoUsers: UserRepository
    val repoMatches: MatchRepository

    fun rollback()
}
