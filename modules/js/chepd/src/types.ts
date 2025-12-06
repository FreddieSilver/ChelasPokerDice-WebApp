// API Types
export interface User {
  id: number;
  name: Name;
  email: Email;
}

export interface UserAuth{
    id: number;
    name: string;
    email: string;
}

export interface Lobby {
  id: number;
  name: Name;
  description: Description;
  owner: User;
  expectedUsers: number;
  players: User[];
  rounds: number;
  timePerRound: number;
  createdAt: string;
}

export interface Name{
    name: string;
}

export interface Email{
    email: string;
}

export interface Description{
    description: string;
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

export interface Problem {
  type: string;
  title: string;
  status: number;
  detail: string;
}
