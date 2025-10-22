package chepd.repositoryJdbi.pt.isel.chepd.jdbi

import pt.isel.chepd.repository.Transaction

import org.jdbi.v3.core.Handle

class TransactionJdbi(
    private val handle: Handle,
) : Transaction {
    override val repoLobbies = RepositoryLobbyJdbi(handle)
    override val repoMatches = RepositoryMatchJdbi(handle)
    override val repoUsers = RepositoryUserJdbi(handle)
    override val repoTurns = RepositoryTurnJdbi(handle)
    override val repoRounds = RepositoryRoundJdbi(handle)
    override val repoDiceRolls = RepositoryDiceRollJdbi(handle)

    override fun rollback() {
        handle.rollback()
    }
}
