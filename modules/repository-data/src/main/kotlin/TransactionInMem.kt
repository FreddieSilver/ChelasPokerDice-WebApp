package chepd.repositoryMem

import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.Transaction
import chepd.repository.UserRepository

class TransactionInMem(
    override val repoLobbies: LobbyRepository,
    override val repoUsers: UserRepository,
    override val repoMatches: MatchRepository,
) : Transaction {
    override fun rollback(): Unit = throw UnsupportedOperationException()
}
