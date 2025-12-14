// API Types

export type Status =
    |"PARTICIPATION"
    |"ACTIVE"
    |"FINISHED"
    |"CLOSED"

export type DiceFace =
    |"NONE"
    |"NINE"
    |"TEN"
    |"JACK"
    |"QUEEN"
    |"KING"
    |"ACE"

export interface User {
  id: number;
  name: string;
  email: string;
  balance: number;
}

export interface UserAuth{
    id: number;
    name: string;
    email: string;
    balance: number;
}

export interface Lobby {
  id: number;
  name: string;
  description: string;
  owner: User;
  expectedUsers: number;
  players: User[];
  rounds: number;
  timePerRound: number;
  createdAt: string;
}


export interface UserRegisterInput {
  name: string;
  email: string;
  password: string;
  invitationCode: string;
}

export interface Invitation {
    code: string;
    createdAt: string;
}


export interface LobbyInput {
  name: string;
  description: string;
  timePerRound: number;
  rounds: number;
  expectedUsers: number;
}

export interface UserLoginInput {
  email: string;
  password: string;
}

export interface TokenOutput {
  token: string;
}

export interface Match {
    id: number;
    lobby: Lobby
    status: Status;
    currentRound: number;
    createdAt: string
}

export interface Round{
    id: number;
    match: Match;
    roundNumber: number;
    currentTurn: number;
    totalAnte: number;
    winner: Winner[] | null;
    roundPlayers: User[];
}

export interface Winner{
    user: User;
    hand: string;
}

export interface Turn{
    id: number;
    round: Round;
    player: User;
    turnNumber: number;
}

export interface DiceRoll{
    id: number;
    turn: Turn;
    rollNumber: number;
    faces: DiceFace[];
}

export interface MatchResult{
    match: Match;
    playerPositions: {
        player: User;
        position: number;
        earnings: number;
    }[];
}

export interface PlayerStats{
    user: User;
    gamesPlayed: number,
    gamesWon: number,
    roundsPlayed: number,
    roundsWon: number,
    totalEarnings: number
}


export interface Problem {
  type: string;
  title: string;
  status: number;
  detail: string;
}
