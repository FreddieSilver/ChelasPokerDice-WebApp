package chepd.repository

import MatchRepository
import UserRepository

interface Transaction {
    val repoLobbies: LobbyRepository
    val repoUsers: UserRepository
    val repoMatches: MatchRepository

    fun rollback()
}
