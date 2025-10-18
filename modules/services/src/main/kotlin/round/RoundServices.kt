package chepd.services.round

import chepd.domain.*
import chepd.repository.DiceRollRepository
import chepd.repository.MatchRepository
import chepd.repository.RoundRepository
import chepd.repository.TurnRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import kotlin.collections.emptyList
import kotlin.math.min

@Named
class RoundServices(
    private val roundRepository: RoundRepository,
    private val matchRepository: MatchRepository,
    private val userRepository: UserRepository,
    private val turnRepository: TurnRepository,
    private val diceRollRepository: DiceRollRepository,
) {
    companion object {
        const val MINIMUM_ANTE_AMOUNT = 10
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun payAnte(
        matchId: Int,
        roundNumber: Int,
        matchPlayerId: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val player = userRepository.findById(matchPlayerId) ?: return failure(RoundError.PlayerNotFound)
        val match = round.match

        match.lobby.players.find { it.id == matchPlayerId } ?: return failure(RoundError.PlayerNotInMatch)
        match.status == Status.PARTICIPATION || return failure(RoundError.RoundAlreadyStarted)
        match.roundPlayers.any { it.id == matchPlayerId } || return failure(RoundError.UnauthorizedAction)
        match.currentRound == roundNumber || return failure(RoundError.UnauthorizedAction)
        player.balance >= MINIMUM_ANTE_AMOUNT || return failure(RoundError.PlayerCannotPayAnte)

        userRepository.updateUser(player.copy(balance = player.balance - MINIMUM_ANTE_AMOUNT))
        matchRepository.addRoundPlayer(matchId = match.id, userId = player.id)
        val updatedRound = roundRepository.updateRound(round.copy(totalAnte = round.totalAnte + MINIMUM_ANTE_AMOUNT))

        return success(updatedRound)
    }

    fun startRound(
        matchId: Int,
        roundNumber: Int,
        lobbyOwnerId: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val match = round.match

        match.roundPlayers.size >= MINIMUM_PLAYERS_TO_START || return failure(RoundError.NotEnoughPlayers)
        match.status == Status.PARTICIPATION || return failure(RoundError.UnauthorizedAction)
        match.lobby.owner.id == lobbyOwnerId || return failure(RoundError.UnauthorizedAction)

        val randomizedPlayers = match.roundPlayers.shuffled()
        randomizedPlayers.forEachIndexed { index: Int, player: User ->
            val turn = turnRepository.createTurn(round = round, player = player, turnNumber = index + 1)
            diceRollRepository.createDiceRoll(turn = turn, rollNumber = 1, faces = emptyList())
        }
        matchRepository.updateMatch(match.copy(status = Status.ACTIVE))
        val updatedRound = roundRepository.findByMatch(matchId = matchId, roundNumber = roundNumber) ?: return failure(RoundError.RoundNotFound)
        return success(updatedRound)
    }

    fun endRound(
        matchId: Int,
        roundNumber: Int,
    ): Either<RoundError, Round> {
        val round = roundRepository.findByMatch(matchId, roundNumber) ?: return failure(RoundError.RoundNotFound)
        val match = round.match
        val turns = turnRepository.findAllByRound(round) ?: return failure(RoundError.TurnNotFound)

        if (turns.isEmpty()) return failure(RoundError.TurnNotFound)

        val hands =
            turns.map { turn: Turn ->
                val diceRoll = diceRollRepository.findByTurn(turn) ?: return failure(RoundError.NoValidRolls)
                PlayerHand(turn.player, diceRoll.faces)
            }

        // evaluate all hands
        val evaluated =
            hands.map { ph: PlayerHand ->
                val (rank, tie) = evaluateHand(ph.faces)
                Triple(ph.player, rank, tie)
            }

        // find the best entry and all tied winners
        val best =
            evaluated.maxWithOrNull {
                    a: Triple<User, Int, List<Int>>,
                    b: Triple<User, Int, List<Int>>,
                ->
                compareEval(a, b)
            } ?: return failure(RoundError.NoValidRolls)
        val winners = evaluated.filter { compareEval(it, best) == 0 }.map { it.first }

        if (winners.isEmpty()) return failure(RoundError.NoValidRolls)

        // split pot equally (integer division); remainder stays in pot or could be assigned to first winner
        val pot = round.totalAnte
        val share = pot / winners.size

        // persist winners on the round
        roundRepository.updateRound(round.copy(winner = winners))

        match.roundPlayers.forEach { user: User -> // move rounds played to roundend
            val playerStats = userRepository.findPlayerStats(user.id) ?: return failure(RoundError.PlayerStatsNotFound)
            if (user in winners) {
                userRepository.updateUser(user.copy(balance = user.balance + share))
                userRepository.updatePlayerStats(
                    playerStats.copy(
                        roundsPlayed = playerStats.roundsPlayed + 1,
                        gamesWon = playerStats.gamesWon + 1,
                        totalEarnings = playerStats.totalEarnings + share,
                    ),
                )
            } else {
                userRepository.updatePlayerStats(playerStats.copy(roundsPlayed = playerStats.roundsPlayed + 1))
            }
        }

        val maxRounds = match.lobby.rounds
        return if (match.currentRound >= maxRounds) {
            matchRepository.updateMatch(match.copy(status = Status.FINISHED))
            val finishedRound = roundRepository.findByMatch(matchId = match.id, roundNumber = roundNumber) ?: return failure(RoundError.RoundNotFound)
            success(finishedRound)
        } else {
            val nextRoundNumber = match.currentRound + 1
            val newMatch =
                matchRepository.updateMatch(
                    match.copy(status = Status.PARTICIPATION, currentRound = nextRoundNumber, roundPlayers = emptyList()),
                )
            val newRound =
                roundRepository.createRound(
                    match = newMatch,
                    roundNumber = nextRoundNumber,
                    currentTurn = 1,
                    totalAnte = 0,
                    winner = emptyList(),
                )
            success(newRound)
        }
    }

    // helper to compute hand ranking and tie-breaker vector
    // rank values: FiveOfKind=8, Four=7, FullHouse=6, Straight=5, Three=4, TwoPair=3, OnePair=2, Bust=1
    fun evaluateHand(faces: List<DiceFace>): Pair<Int, List<Int>> {
        val ords = faces.map { it.ordinal }
        val counts = ords.groupingBy { it }.eachCount().toMutableMap()

        val byCountThenFace =
            counts.entries.sortedWith(
                compareByDescending<Map.Entry<Int, Int>> { it.value }
                    .thenByDescending { it.key },
            )

        val distinctOrds = ords.distinct().sorted()
        val sortedDesc = ords.sortedDescending()

        // detect straight: 5 distinct and contiguous (max - min == 4)
        val isStraight = distinctOrds.size == 5 && (distinctOrds.last() - distinctOrds.first() == 4)

        return when {
            // Five of a Kind
            byCountThenFace[0].value == 5 -> {
                val five = byCountThenFace[0].key
                8 to listOf(five)
            }
            // Four of a Kind
            byCountThenFace[0].value == 4 -> {
                val quad = byCountThenFace[0].key
                val kicker = byCountThenFace.first { it.value == 1 }.key
                7 to listOf(quad, kicker)
            }
            // Full House (3 + 2)
            byCountThenFace[0].value == 3 && byCountThenFace.size >= 2 && byCountThenFace[1].value == 2 -> {
                val triple = byCountThenFace[0].key
                val pair = byCountThenFace[1].key
                6 to listOf(triple, pair)
            }
            // Straight
            isStraight -> {
                // tie-breaker: highest card in straight
                val high = distinctOrds.maxOrNull() ?: 0
                5 to listOf(high)
            }
            // Three of a Kind
            byCountThenFace[0].value == 3 -> {
                val triple = byCountThenFace[0].key
                val kickers = byCountThenFace.filter { it.value == 1 }.map { it.key }.sortedDescending()
                4 to (listOf(triple) + kickers)
            }
            // Two Pair
            byCountThenFace[0].value == 2 && byCountThenFace.getOrNull(1)?.value == 2 -> {
                val pairHigh = byCountThenFace[0].key
                val pairLow = byCountThenFace[1].key
                val kicker = byCountThenFace.firstOrNull { it.value == 1 }?.key ?: -1
                3 to listOf(pairHigh, pairLow, kicker)
            }
            // One Pair
            byCountThenFace[0].value == 2 -> {
                val pair = byCountThenFace[0].key
                val kickers = byCountThenFace.filter { it.value == 1 }.map { it.key }.sortedDescending()
                2 to (listOf(pair) + kickers)
            }
            else -> {
                1 to sortedDesc
            }
        }
    }

    // comparator: higher rank / higher tie vector is better
    fun compareEval(
        a: Triple<User, Int, List<Int>>,
        b: Triple<User, Int, List<Int>>,
    ): Int {
        if (a.second != b.second) return a.second.compareTo(b.second)
        val la = a.third
        val lb = b.third
        val n = min(la.size, lb.size)
        for (i in 0 until n) {
            if (la[i] != lb[i]) return la[i].compareTo(lb[i])
        }
        return la.size.compareTo(lb.size)
    }
}
