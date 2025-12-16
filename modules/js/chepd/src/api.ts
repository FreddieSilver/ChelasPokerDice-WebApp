import type {
    Lobby,
    Round,
    LobbyInput,
    UserLoginInput, TokenOutput,
    UserRegisterInput, Match,
    PlayerStats, DiceFace, Turn, DiceRoll, Invitation, UserAuth, MatchResult
} from "./types";
import { getErrorDescription } from "./errorDescriptions";

const API_BASE_URL = "/api";

class ApiError extends Error {
  public status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export function getAuthHeaders(): Record<string, string> {
    return {
        "Content-Type": "application/json",
        "Accept": "application/json"
    };
}

async function fetchApi<T>(path: string, options: RequestInit = {}): Promise<T> {
    const response = await fetch(`/api${path}`, {
        ...options,
        headers: {
            ...getAuthHeaders(),
            ...options.headers,
        },

        credentials: "include",
    });

  if (!response.ok) {
    const error = await response
      .json()
      .catch(() => ({ title: "Unknown error" }));
    const errorMessage = error.title
      ? getErrorDescription(error.title)
      : response.statusText;
    throw new ApiError(response.status, errorMessage);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json();
}

export const api = {
  // Users
  async createUser(input: UserRegisterInput): Promise<string> {
    const response = await fetch(`${API_BASE_URL}/users`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
    });

    if (!response.ok) {
      const error = await response
        .json()
        .catch(() => ({ title: "Unknown error" }));
      const errorMessage = error.title
        ? getErrorDescription(error.title)
        : response.statusText;
      throw new ApiError(response.status, errorMessage);
    }

    return response.headers.get("Location") || "";
  },

  async login(
      input: UserLoginInput
  ): Promise<TokenOutput> {
    return fetchApi<TokenOutput>("/users/login", {
      method: "POST",
      body: JSON.stringify(input),
    });
  },

    async getMe(): Promise<UserAuth> {
      return fetchApi<UserAuth>("/me")
    },


  async logout(): Promise<void> {
    return fetchApi<void>("/logout", {
      method: "POST",
      headers: getAuthHeaders(),
    });
  },

  // Lobbies
  async getAllLobbies(): Promise<Lobby[]> {
    return fetchApi<Lobby[]>("/lobbies",{
      headers: getAuthHeaders(),
    });
  },

  async getLobbyDetails(lobbyId: number): Promise<Lobby> {
    return fetchApi<Lobby>(`/lobbies/${lobbyId}`);
  },

  async createLobby(input: LobbyInput): Promise<any> {
    return fetchApi<number>("/lobbies", {
      method: "POST",
      headers: getAuthHeaders(),
      body: JSON.stringify(input),
    });
  },

    async joinLobby(lobbyId: number): Promise<void> {
        return fetchApi<void>(`/lobbies/${lobbyId}`, {
            method: "PUT",
            headers: getAuthHeaders(),
        });
    },

    async leaveLobby(lobbyId: number): Promise<void> {
        return fetchApi<void>(`/lobbies/${lobbyId}/leave`, {
            method: "PATCH",
            headers: getAuthHeaders(),
        });
    },

    async deleteLobby(lobbyId: number): Promise<void> {
        return fetchApi<void>(`/lobbies/delete/${lobbyId}`, {
            method: "DELETE",
            headers: getAuthHeaders(),
        });
    },

    async startMatch(lobbyId: number): Promise<Match> {
        return fetchApi<Match>(`/${lobbyId}/match`, {
            method: "POST",
            headers: getAuthHeaders(),
        });
    },

    async endMatch(matchId:number):Promise<void>{
      return fetchApi<void>(`/match/${matchId}/end`, {
          method: "POST",
          headers: getAuthHeaders(),
      });
    },

    async getMatch(matchId: number): Promise<Match> {
        return fetchApi<Match>(`/match/${matchId}`, {
            headers: getAuthHeaders(),
        });
    },

    async getMatchResults(matchId: number): Promise<MatchResult> {
        return fetchApi<MatchResult>(`/match/${matchId}/result`, {
            method: "GET",
            headers: getAuthHeaders(),
        });
    },

    async startRound(matchId:number, roundNumber:number ):Promise<Round>{
        return fetchApi<Round>(`/matches/${matchId}/rounds/${roundNumber}/start`, {
            method: "POST",
            headers: getAuthHeaders(),
        });

    },

    async getRound(matchId:number, roundId:number ):Promise<Round>{
      return fetchApi<Round>(`/matches/${matchId}/rounds/${roundId}`,{
          method: "GET",
          headers:  getAuthHeaders(),
      });
    },

    async endRound(matchId:number, roundNumber:number ):Promise<Round>{
        return fetchApi<Round>(`/matches/${matchId}/rounds/${roundNumber}/end`, {
            method: "POST",
            headers: getAuthHeaders(),
        });
    },

    async playerTurn(matchId:number, roundNumber:number, turnNumber:number, heldDice:DiceFace[] ):Promise<DiceRoll>{
        return fetchApi<DiceRoll>(`/matches/${matchId}/rounds/${roundNumber}/turns/${turnNumber}/start`, {
            method: "POST",
            headers: {
                ...getAuthHeaders(),
                "Content-Type": "application/json"
            },
            body: JSON.stringify(heldDice),
        });
    },

    async getTurn(matchId:number, roundNumber:number ,turnNumber:number ):Promise<Turn>{
      return fetchApi<Turn>(`/matches/${matchId}/rounds/${roundNumber}/turns/${turnNumber}`,{
            method: "GET",
            headers:  getAuthHeaders(),
      })
    },

    async getInviteCode():Promise<Invitation>{
        return fetchApi<Invitation>(`/invite`,{
            method: "GET",
            headers:  getAuthHeaders(),
        })
    },

    async getAllTurnDice(matchId:number, roundNumber:number ):Promise<DiceRoll[]>{
      return fetchApi<DiceRoll[]>(`/matches/${matchId}/rounds/${roundNumber}/turns/dice`,{
            method: "GET",
            headers:  getAuthHeaders(),
      })
    },




    async getUserProfile(): Promise<PlayerStats> {
        return fetchApi<PlayerStats>("/users/about", {
          method: "GET",
          headers: getAuthHeaders(),
        });
    }
};

export { ApiError };

