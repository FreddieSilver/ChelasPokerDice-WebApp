// API Types
export interface User {
  id: number;
  name: string;
  email: string;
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

export interface TimeSlot {
  id: number;
  eventId: number;
  startTime: string;
  durationInMinutes: number;
  owner?: User | null;
}

export interface Participant {
  id: number;
  user: User;
  slot: TimeSlot;
}

export interface UserRegisterInput {
  name: string;
  email: string;
  password: string;
  invitation: string;
}




export interface LobbyInput {
  title: string;
  description: string;
  selectionType: "SINGLE" | "MULTIPLE";
}

export interface UserLoginInput {
  email: string;
  password: string;
}

export interface TokenOutput {
  token: string;
}

export interface Problem {
  type: string;
  title: string;
  status: number;
  detail: string;
}
