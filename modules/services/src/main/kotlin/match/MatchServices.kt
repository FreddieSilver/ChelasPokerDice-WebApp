package chepd.services.match

import RoundRepository
import TurnRepository
import chepd.domain.*
import chepd.repository.LobbyRepository
import chepd.repository.MatchRepository
import chepd.repository.UserRepository
import chepd.services.Either
import chepd.services.failure
import chepd.services.success
import jakarta.inject.Named
import kotlin.collections.emptyList
import kotlin.math.min
import kotlin.text.compareTo

@Named
class MatchServices(
    private val lobbyRepository: LobbyRepository,
    private val matchRepository: MatchRepository,
    private val roundRepository: RoundRepository,
    private val userRepository: UserRepository,
    private val turnRepository: TurnRepository,
) {
    companion object {
        const val WAIT_TIME_FOR_LOBBY_START = 5L
        const val MINIMUM_ANTE_AMOUNT = 10L
        const val MINIMUM_PLAYERS_TO_START = 2
    }

        fun startMatch(lobbyId: Int): Either<MatchError, Match> {
            val lobby = lobbyRepository.findById(lobbyId) ?: return failure(MatchError.MatchNotFound)

            val isFull = lobby.players.size == lobby.expectedUsers
            val timerElapsed = java.time.LocalDateTime.now().isAfter(lobby.createdAt.plusMinutes(WAIT_TIME_FOR_LOBBY_START))
            val enoughPlayers = lobby.players.size >= MINIMUM_PLAYERS_TO_START

            if (!(isFull || (enoughPlayers && timerElapsed))) {
                return failure(MatchError.NotEnoughPlayers)
            }

            val match = matchRepository.createMatch(lobby = lobby, Status.PARTICIPATION, currentRound = 0, createdAt = java.time.LocalDateTime.now())
            roundRepository.createRound(match = match, roundNumber = 1, currentTurn = 1, totalAnte = 0, winner = emptyList<User>())
            return success(match)
        }


    fun payAnte(matchId: Int, matchPlayerId: Int): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)

        match.status == Status.PARTICIPATION || return failure(MatchError.RoundAlreadyStarted)
        match.roundPlayers.any { it.id == matchPlayerId } || return failure(MatchError.UnauthorizedAction)
        val player = match.lobby.players.find { it.id == matchPlayerId } ?: return failure(MatchError.PlayerNotInMatch)
        player.balance >= MINIMUM_ANTE_AMOUNT || return failure(MatchError.PlayerCannotPayAnte)

        val user = userRepository.updateBalance(id = player.id, balance = player.balance - MINIMUM_ANTE_AMOUNT)
        val updatedMatch = matchRepository.addRoundPlayer(matchId = match.id, user = user)
        roundRepository.incrementTotalAnte(matchId = match.id, amount = MINIMUM_ANTE_AMOUNT)

        return success(updatedMatch)
    }

    fun startRound(matchId: Int, lobbyOwnerId: Int): Either<MatchError, Match> { // should be moved to RoundServices
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)

        match.roundPlayers.size >= MINIMUM_PLAYERS_TO_START || return failure(MatchError.NotEnoughPlayers)
        match.status == Status.PARTICIPATION || return failure(MatchError.UnauthorizedAction)
        match.lobby.owner.id == lobbyOwnerId || return failure(MatchError.UnauthorizedAction)

        val round = roundRepository.findByMatchId(matchId) ?: return failure(MatchError.RoundNotFound)
        val randomizedPlayers = match.roundPlayers.shuffled()
        randomizedPlayers.forEachIndexed { index, player ->
            val turn = turnRepository.createTurn(round = round, player = player, turnNumber = index + 1)
            diceRollRepository.createDiceRoll(turn = turn, rollNumber = 1, dice = emptyList<DiceFace>())
        }
        val updatedMatch= matchRepository.updateMatchStatus(matchId = match.id, status = Status.ACTIVE)
        return success(updatedMatch)
    }

    fun playerTurn(matchId: Int, matchPlayerId: Int, heldDice: List<DiceFace>): Either<MatchError, Match> {
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound) // function should be moved to TurnServices
        val round = roundRepository.findByMatch(matchId, match.currentRound) ?: return failure(MatchError.RoundNotFound)
        val turn = turnRepository.findByRound(round.id, round.currentTurnNumber) ?: return failure(MatchError.TurnNotFound)

        turn.player.id == matchPlayerId || return failure(MatchError.UnauthorizedAction)
        match.status == Status.ACTIVE || return failure(MatchError.UnauthorizedAction)

        val diceRoll = diceRollRepository.findByTurnId(turn.id) ?: return failure(MatchError.UnauthorizedAction)
        val currentRollNumber = diceRoll.rollNumber

        // helper to roll N random dice
        fun rollN(n: Int): List<DiceFace> =
            List(n) { DiceFace.entries.toTypedArray().random() }

        when (currentRollNumber) {
            1 -> {
                if (heldDice.isNotEmpty()) return failure(MatchError.UnauthorizedAction)
                val newFaces = rollN(5)
                diceRollRepository.updateDiceRoll(turn = turn, rollNumber = currentRollNumber + 1, faces = newFaces)
            }
            2, 3 -> {
                val available = diceRoll?.faces ?: emptyList<DiceFace>()
                if (heldDice.any { it !in available }) return failure(MatchError.UnauthorizedAction)

                val toRoll = 5 - heldDice.size
                val newFaces = heldDice + rollN(toRoll)
                diceRollRepository.updateDiceRoll(turn = turn, rollNumber = currentRollNumber + 1, faces = newFaces)

                if (currentRollNumber == 3) {
                    roundRepository.advanceTurnNumber(roundId = round.id, currentTurnNumber = round.currentTurnNumber + 1)
                }
            }
            else -> return failure(MatchError.UnauthorizedAction)
        }
        return success(match)
    }

    fun endRound(matchId: Int): Either<MatchError, Match> { // should be moved to RoundServices
        val match = matchRepository.findById(matchId) ?: return failure(MatchError.MatchNotFound)
        val round = roundRepository.findByMatch(matchId, match.currentRound) ?: return failure(MatchError.RoundNotFound)

        val turns = turnRepository.findByRound(round.id) ?: return failure(MatchError.TurnNotFound)
        if (turns.isEmpty()) return failure(MatchError.TurnNotFound)

        data class PlayerHand(val player: User, val faces: List<DiceFace>)

        val hands = turns.mapNotNull { turn ->
            val rolls = diceRollRepository.findByTurnId(turn.id) ?: emptyList()
            val last = rolls.maxByOrNull { it.rollNumber } ?: return@mapNotNull null
            if (last.faces.size != 5) return@mapNotNull null
            PlayerHand(turn.player, last.faces)
        }

        if (hands.isEmpty()) return failure(MatchError.NoValidRolls)

        // evaluate all hands
        val evaluated = hands.map { ph ->
            val (rank, tie) = evaluateHand(ph.faces)
            Triple(ph.player, rank, tie)
        }

        // comparator: higher rank / higher tie vector is better
        fun compareEval(a: Triple<User, Int, List<Int>>, b: Triple<User, Int, List<Int>>): Int {
            if (a.second != b.second) return a.second.compareTo(b.second)
            val la = a.third
            val lb = b.third
            val n = min(la.size, lb.size)
            for (i in 0 until n) {
                if (la[i] != lb[i]) return la[i].compareTo(lb[i])
            }
            return la.size.compareTo(lb.size)
        }

        // find best entry and all tied winners
        val best = evaluated.maxWithOrNull { a, b -> compareEval(a, b) } ?: return failure(MatchError.NoValidRolls)
        val winners = evaluated.filter { compareEval(it, best) == 0 }.map { it.first }

        if (winners.isEmpty()) return failure(MatchError.NoValidRolls)

        // split pot equally (integer division); remainder stays in pot or could be assigned to first winner
        val pot = round.totalAnte
        val share = if (winners.isNotEmpty()) pot / winners.size else 0

        winners.forEach { winner ->
            val updatedUser = userRepository.updateBalance(id = winner.id, balance = winner.balance + share)
            // update player in match if repository supports it
            matchRepository.updatePlayerIfPresent(matchId = match.id, user = updatedUser)
        }

        // persist winners on the round
        roundRepository.setWinners(roundId = round.id, winners = winners)

        val maxRounds = match.lobby.rounds // adjust property name if your Lobby uses a different field
        if (match.currentRound >= maxRounds) {
            return endMatch(match)
        } else {
            val nextRoundNumber = match.currentRound + 1
            val newMatch = matchRepository.updateMatch(matchId = match.id, status = Status.PARTICIPATION, roundNumber = nextRoundNumber, roundPlayers = emptyList<User>())
            roundRepository.createRound(match = newMatch, roundNumber = nextRoundNumber, currentTurn = 1, totalAnte = 0, winner = emptyList<User>())
            return success(newMatch)
        }
    }

    fun endMatch(match: Match): Either<MatchError, Match> {
        val updatedMatch = matchRepository.updateMatchStatus(matchId = match.id, status = Status.FINISHED)  ?: return failure(MatchError.MatchNotFound)
        // increment games played for all match players
        updatedMatch.roundPlayers.forEach { p: User ->
            playerStatsRepository.incrementGamesPlayed(p.id, 1)
        }

        // determine match winner(s) by counting round wins stored on rounds
        val rounds = roundRepository.findByMatch(match.id) ?: emptyList()
        val winCounts = mutableMapOf<Int, Int>()
        rounds.forEach { r: Round ->
            r.winner.forEach { w ->
                winCounts[w.id] = winCounts.getOrDefault(w.id, 0) + 1
            }
        }

        val maxWins = winCounts.values.maxOrNull() ?: 0
        val winners = winCounts.filter { it.value == maxWins && maxWins > 0 }.keys

        // increment games won for winner(s)
        winners.forEach { winnerId ->
            playerStatsRepository.incrementGamesWon(winnerId, 1)
        }

        return success(updatedMatch)
    }

    // helper to compute hand ranking and tie-breaker vector
    // rank values: FiveOfKind=8, Four=7, FullHouse=6, Straight=5, Three=4, TwoPair=3, OnePair=2, Bust=1
    fun evaluateHand(faces: List<DiceFace>): Pair<Int, List<Int>> {
        val ords = faces.map { it.ordinal }
        val counts = ords.groupingBy { it }.eachCount().toMutableMap()

        val byCountThenFace = counts.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>>{ it.value }
            .thenByDescending { it.key })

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
}