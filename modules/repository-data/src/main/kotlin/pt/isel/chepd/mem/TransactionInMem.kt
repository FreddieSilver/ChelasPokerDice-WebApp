package chepd.repositoryMem.pt.isel.chepd.mem

import pt.isel.chepd.repository.DiceRollRepository
import pt.isel.chepd.repository.LobbyRepository
import pt.isel.chepd.repository.MatchRepository
import pt.isel.chepd.repository.RoundRepository
import pt.isel.chepd.repository.Transaction
import pt.isel.chepd.repository.TurnRepository
import pt.isel.chepd.repository.UserRepository

class TransactionInMem(
    override val repoLobbies: LobbyRepository,
    override val repoUsers: UserRepository,
    override val repoMatches: MatchRepository,
    override val repoRounds: RoundRepository,
    override val repoTurns: TurnRepository,
    override val repoDiceRolls: DiceRollRepository,
) : Transaction {
    override fun rollback(): Unit = throw UnsupportedOperationException()
}
