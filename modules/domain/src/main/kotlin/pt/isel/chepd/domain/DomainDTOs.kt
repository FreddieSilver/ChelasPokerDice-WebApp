package pt.isel.chepd.domain

import java.time.Instant
import java.time.LocalDateTime

data class UserDTO(
    val id: Int,
    val name: String,
    val balance: Int,
) {
    companion object {
        fun from(u: User) = UserDTO(u.id, u.name.name, u.balance)
    }
}

data class PlayerStatsDTO(
    val player: UserDTO,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val roundsPlayed: Int,
    val roundsWon: Int,
    val totalEarnings: Int,
) {
    companion object {
        fun from(ps: PlayerStats) =
            PlayerStatsDTO(
                player = UserDTO.from(ps.player),
                gamesPlayed = ps.gamesPlayed,
                gamesWon = ps.gamesWon,
                roundsPlayed = ps.roundsPlayed,
                roundsWon = ps.roundsWon,
                totalEarnings = ps.totalEarnings,
            )
    }
}

data class TurnDTO(
    val id: Int,
    val round: RoundDTO,
    val player: UserDTO,
    val turnNumber: Int,
) {
    companion object {
        fun from(t: Turn) =
            TurnDTO(
                id = t.id,
                round = RoundDTO.from(t.round),
                player = UserDTO.from(t.player),
                turnNumber = t.turnNumber,
            )
    }
}

data class WinnerDTO(
    val user: UserDTO,
    val hand: String,
) {
    companion object {
        fun from(w: Winner) =
            WinnerDTO(
                user = UserDTO.from(w.user),
                hand = w.hand,
            )
    }
}

data class RoundDTO(
    val id: Int,
    val match: MatchDTO,
    val roundNumber: Int,
    val currentTurn: Int,
    val totalAnte: Int,
    val winner: List<WinnerDTO>,
    val roundPlayers: List<UserDTO>,
) {
    companion object {
        fun from(r: Round) =
            RoundDTO(
                id = r.id,
                match = MatchDTO.from(r.match),
                roundNumber = r.roundNumber,
                currentTurn = r.currentTurn,
                totalAnte = r.totalAnte,
                winner = r.winner.map { WinnerDTO.from(it) },
                roundPlayers = r.roundPlayers.map { UserDTO.from(it) },
            )
    }
}

data class MatchDTO(
    val id: Int,
    val lobby: LobbyDTO,
    val status: Status,
    val currentRound: Int,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(m: Match) =
            MatchDTO(
                id = m.id,
                lobby = LobbyDTO.from(m.lobby),
                status = m.status,
                currentRound = m.currentRound,
                createdAt = m.createdAt,
            )
    }
}

data class LobbyDTO(
    val id: Int,
    val expectedUsers: Int,
    val owner: UserDTO,
    val players: List<UserDTO>,
    val rounds: Int,
    val timePerRound: Int,
    val name: String,
    val description: String,
    var createdAt: Instant,
) {
    companion object {
        fun from(l: Lobby) =
            LobbyDTO(
                id = l.id,
                expectedUsers = l.expectedUsers,
                owner = UserDTO.from(l.owner),
                players = l.players.map { UserDTO.from(it) },
                rounds = l.rounds,
                timePerRound = l.timePerRound,
                name = l.name.name,
                description = l.description.description,
                createdAt = l.createdAt,
            )
    }
}

data class PlayerHandDTO(val player: UserDTO, val score: Int) {
    companion object {
        fun from(ph: PlayerHand) =
            PlayerHandDTO(
                player = UserDTO.from(ph.player),
                score = ph.score,
            )
    }
}

data class DiceRollDTO(
    val id: Int,
    val turn: TurnDTO,
    val rollNumber: Int,
    val faces: List<DiceFace>,
) {
    companion object {
        fun from(dr: DiceRoll) =
            DiceRollDTO(
                id = dr.id,
                turn = TurnDTO.from(dr.turn),
                rollNumber = dr.rollNumber,
                faces = dr.faces,
            )
    }
}

data class MatchResult(
    val match: MatchDTO,
    val playerPositions: List<PlayerResults>,
)

data class PlayerResults(
    val player: UserDTO,
    val position: Int,
    val earnings: Int,
)
