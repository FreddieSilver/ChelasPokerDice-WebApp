package chepd.repositoryMem.pt.isel.chepd.mem

import pt.isel.chepd.repository.Transaction
import pt.isel.chepd.repository.TransactionManager

class TransactionManagerInMem : TransactionManager {
    private val repoLobbies = RepositoryLobbyInMem()
    private val repoUsers = RepositoryUserInMem()
    private val repoMatches = RepositoryMatchInMem()
    private val repoRounds = RepositoryRoundInMem()
    private val repoTurns = RepositoryTurnInMem()
    private val repoDiceRolls = RepositoryDiceRollInMem()

    override fun <R> run(block: Transaction.() -> R): R =
        block(
            TransactionInMem(
                repoLobbies = repoLobbies,
                repoUsers,
                repoMatches = repoMatches,
                repoRounds = repoRounds,
                repoTurns,
                repoDiceRolls,
            ),
        )
}
