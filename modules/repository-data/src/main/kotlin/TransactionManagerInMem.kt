package chepd.repositoryMem

import chepd.repository.Transaction
import chepd.repository.TransactionManager

class TransactionManagerInMem : TransactionManager {
    private val repoLobbies = RepositoryLobbyInMem() // TODO()
    private val repoUsers = RepositoryUserInMem()
    // private val repoMatches = RepositoryMatchInMem() // TODO()

    override fun <R> run(block: Transaction.() -> R): R = block(TransactionInMem(repoLobbies = TODO(), repoUsers, repoMatches = TODO()))
}
