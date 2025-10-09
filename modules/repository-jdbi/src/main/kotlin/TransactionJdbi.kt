package chepd.repositoryJdbi

import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.Transaction
import org.jdbi.v3.core.Handle

class TransactionJdbi(
    private val handle: Handle,
) : Transaction {
    override val repoLobbies = TODO(),
    override val repoMatches = TODO(),
    override val repoUsers = RepositoryUserJdbi(handle)

    override fun rollback() {
        handle.rollback()
    }
}