package pt.isel.chepd.services.match

import jakarta.inject.Named
import pt.isel.chepd.domain.*
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.event.Event
import pt.isel.chepd.services.event.EventNotificationsService
import pt.isel.chepd.services.event.EventType
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success
import java.time.Duration
import java.time.Instant

@Named
class MatchServices(
    private val trxManager: TransactionManager,
    private val eventService: EventNotificationsService,
) {
    companion object {
        const val WAIT_TIME_FOR_LOBBY_START_MINUTES = 5L
        const val MINIMUM_PLAYERS_TO_START = 2
    }

    fun startMatch(
        lobbyId: Int,
        ownerId: Int,
    ): Either<MatchError, MatchDTO> {
        return trxManager.run {
            val lobby = repoLobbies.findById(lobbyId) ?: return@run failure(MatchError.LobbyNotFound)

            if (repoMatches.findByLobbyId(lobbyId) != null) return@run failure(MatchError.LobbyAlreadyHasMatch)
            val isFull = lobby.players.size == lobby.expectedUsers
            val tooLate =
                Instant.now().isAfter(lobby.createdAt.plus(Duration.ofMinutes(WAIT_TIME_FOR_LOBBY_START_MINUTES)))
            val notEnoughPlayers = lobby.players.size < MINIMUM_PLAYERS_TO_START

            if ((!isFull && (notEnoughPlayers || tooLate))) {
                return@run failure(MatchError.NotEnoughPlayers)
            }
            if (lobby.owner.id != ownerId) return@run failure(MatchError.PlayerCannotStartMatch)

            val match =
                repoMatches.createMatch(
                    lobby = lobby,
                    Status.PARTICIPATION,
                    currentRound = 1,
                    createdAt = java.time.LocalDateTime.now(),
                )
            repoRounds.createRound(
                match = match,
                roundNumber = 1,
                currentTurn = 1,
                totalAnte = 0,
                winner = emptyList(),
                roundPlayers = emptyList(),
            )
            try {
                eventService.notifyLobby(
                    lobbyId,
                    Event(
                        type = EventType.MATCH_STARTED,
                        id = lobbyId,
                        message = "Match Started",
                        data = mapOf("match" to MatchDTO.from(match)),
                    ),
                )
            } catch (_: Throwable) {
                // non-fatal
            }
            success(MatchDTO.from(match))
        }
    }

    fun endMatch(
        matchId: Int,
        ownerId: Int,
    ): Either<MatchError, MatchResult> {
        return trxManager.run {
            var match = repoMatches.findById(matchId) ?: return@run failure(MatchError.MatchNotFound)
            val rounds = repoRounds.findAllByMatch(matchId)

            if (match.status == Status.CLOSED) return@run failure(MatchError.MatchAlreadyEnded)
            match.status == Status.FINISHED || return@run failure(MatchError.MatchHasNotFinished)
            match.lobby.owner.id == ownerId || return@run failure(MatchError.PlayerCannotEndMatch)

            val earnings = computeEarnings(rounds)
            val maxEarnings = earnings.values.maxOrNull() ?: 0
            val winnersByEarnings = earnings.filter { it.value == maxEarnings && maxEarnings > 0 }.keys
            match.lobby.players.forEach { p: User ->
                val playerStats = repoUsers.findPlayerStats(p.id) ?: return@run failure(MatchError.PlayerStatsNotFound)
                if (p.id in winnersByEarnings) {
                    repoUsers.updatePlayerStats(
                        playerStats.copy(
                            gamesPlayed = playerStats.gamesPlayed + 1,
                            gamesWon = playerStats.gamesWon + 1,
                        ),
                    )
                } else {
                    repoUsers.updatePlayerStats(playerStats.copy(gamesPlayed = playerStats.gamesPlayed + 1))
                }
            }
            match = repoMatches.updateMatch(match.copy(status = Status.CLOSED))
            val lobbyId = match.lobby.id
            val matchResult = buildMatchResult(match, earnings)
            try {
                eventService.notifyLobby(
                    lobbyId,
                    Event(
                        type = EventType.MATCH_ENDED,
                        id = lobbyId,
                        message = "Match Ended",
                        data = mapOf("matchResult" to matchResult),
                    ),
                )
                eventService.closeMatchConnections(lobbyId)
            } catch (_: Throwable) {
                // non-fatal
            }
            success(matchResult)
        }
    }

    private fun computeEarnings(rounds: List<Round>): Map<Int, Int> {
        val earnings = mutableMapOf<Int, Int>()
        rounds.forEach { r ->
            if (r.winner.isNotEmpty()) {
                val share = if (r.totalAnte > 0) r.totalAnte / r.winner.size else 0
                r.winner.forEach { w ->
                    earnings[w.user.id] = earnings.getOrDefault(w.user.id, 0) + share
                }
            }
        }
        return earnings
    }

    private fun buildMatchResult(
        match: Match,
        earnings: Map<Int, Int>,
    ): MatchResult {
        val playerEarnings = match.lobby.players.map { player -> player to earnings.getOrDefault(player.id, 0) }
        val sorted =
            playerEarnings.sortedWith(
                compareByDescending<Pair<User, Int>> { it.second }.thenBy { it.first.id },
            )

        val playerPositions = mutableListOf<PlayerResults>()
        var position = 0
        var lastEarnings: Int? = null
        var playersSeen = 0
        for ((player, earn) in sorted) {
            playersSeen++
            if (lastEarnings == null || earn != lastEarnings) {
                position = playersSeen
                lastEarnings = earn
            }
            playerPositions.add(PlayerResults(player = UserDTO.from(player), position = position, earnings = earn))
        }

        return MatchResult(
            match = MatchDTO.from(match),
            playerPositions = playerPositions,
        )
    }

    fun getMatch(
        matchId: Int,
        id: Int,
    ): Either<MatchError, MatchDTO> {
        return trxManager.run {
            val match = repoMatches.findById(matchId) ?: return@run failure(MatchError.MatchNotFound)
            match.lobby.players.find { it.id == id } ?: return@run failure(MatchError.UserNotFound)
            success(MatchDTO.from(match))
        }
    }

    fun getMatchResult(
        matchId: Int,
        id: Int,
    ): Either<MatchError, MatchResult> {
        return trxManager.run {
            val match = repoMatches.findById(matchId) ?: return@run failure(MatchError.MatchNotFound)
            match.lobby.players.find { it.id == id } ?: return@run failure(MatchError.UserNotFound)
            if (match.status != Status.CLOSED) return@run failure(MatchError.MatchNotFinished)
            val rounds = repoRounds.findAllByMatch(matchId)
            val earnings = computeEarnings(rounds)
            val matchResult = buildMatchResult(match, earnings)
            success(matchResult)
        }
    }
}
