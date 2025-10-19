package chepd.repositoryMem

import chepd.repository.DiceRollRepository
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.RoundRepository
import chepd.repository.Transaction
import chepd.repository.TurnRepository
import chepd.repository.UserRepository

class TransactionInMem(
    override val repoLobbies: LobbyRepository,
    override val repoUsers: UserRepository,
    override val repoMatches: MatchRepository,
    override val repoRounds: RoundRepository,
    //override val repoTurns: TurnRepository,
    override val repoDiceRolls: DiceRollRepository,
) : Transaction {
    override fun rollback(): Unit = throw UnsupportedOperationException()
}
