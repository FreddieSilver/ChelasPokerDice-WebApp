package chepd.repositoryJdbi

import chepd.repository.Transaction
import chepd.repository.TransactionManager
import org.jdbi.v3.core.Jdbi

class TransactionManagerJdbi(
    private val jdbi: Jdbi,
) : TransactionManager {
    override fun <R> run(block: Transaction.() -> R): R =
        jdbi.inTransaction<R, Exception> { handle ->
            val transaction = TransactionJdbi(handle)
            block(transaction)
        }
}
