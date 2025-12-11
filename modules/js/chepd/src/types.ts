// API Types

export type Status =
    |"PARTICIPATION"
    |"ACTIVE"
    |"FINISHED"
    |"CLOSED"

export interface User {
  id: number;
  name: string;
  email: Email;
}

export interface UserAuth{
    id: number;
    name: string;
    email: string;
}

export interface Lobby {
  id: number;
  name: string;
  description: Description;
  owner: User;
  expectedUsers: number;
  players: User[];
  rounds: number;
  timePerRound: number;
  createdAt: string;
}


export interface Email{
    email: string;
}

export interface Description{
    description: string;
}


export interface UserRegisterInput {
  name: string;
  email: string;
  password: string;
  invitationCode: string;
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
