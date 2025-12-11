import { useAuth } from "../AuthContext";
import "../styles/App.css";
import type { PlayerStats } from "../types.ts";
import { useEffect, useReducer } from "react";
import { api } from "../api.ts";

type State = {
  playerStats: PlayerStats | null;
  loading: boolean;
  error: string | null;
};

type Action =
  | { type: "fetching" }
  | { type: "fetch-success"; playerStats: PlayerStats }
  | { type: "fetch-error"; message: string };

function reducer(state: State, action: Action): State {
  switch (action.type) {
    case "fetching":
      return { ...state, loading: true, error: null };
    case "fetch-success":
      return { ...state, playerStats: action.playerStats, loading: false, error: null };
    case "fetch-error":
      return { ...state, loading: false, error: action.message };
    default:
      return state;
  }
}

const initialState: State = {
  playerStats: null,
  loading: true,
  error: null,
};

export function UserProfile() {
  const { user } = useAuth();
  const [state, dispatch] = useReducer(reducer, initialState);

  useEffect(() => {
    const fetchProfile = async () => {
      dispatch({ type: "fetching" });
      try {
        const data = await api.getUserProfile();
        dispatch({ type: "fetch-success", playerStats: data });
      } catch (err) {
        console.error("Failed to fetch user data:", err);
        dispatch({ type: "fetch-error", message: "Failed to load profile." });
      }
    };

    fetchProfile();
  }, []);

  if (state.loading) {
    return <div className="user-profile-loading">Loading profile…</div>;
  }

  if (state.error) {
    return <div className="user-profile-error">{state.error}</div>;
  }

  if (!user) {
    return <div className="user-profile-no-user">You must be logged in to view your profile.</div>;
  }

  const stats = state.playerStats;


  return (
    <div className="user-profile-container">
      <h2>User Profile</h2>
      <div className="user-profile-card">
        <header className="user-profile-header">
          <div className="user-profile-meta">
            <h2 className="user-name">{user.name}</h2>
            <div className="user-email">{user.email}</div>
          </div>
        </header>

        <section className="user-profile-section">
          <h3 className="section-title">Player Statistics</h3>

          {stats ? (
            <div className="user-stats-grid">
              <div className="stat-item">
                <div className="stat-value">{stats.gamesPlayed}</div>
                <div className="stat-label">Games Played</div>
              </div>
              <div className="stat-item">
                <div className="stat-value">{stats.gamesWon}</div>
                <div className="stat-label">Games Won</div>
              </div>
              <div className="stat-item">
                <div className="stat-value">{stats.roundsPlayed}</div>
                <div className="stat-label">Rounds Played</div>
              </div>
              <div className="stat-item">
                <div className="stat-value">{stats.roundsWon}</div>
                <div className="stat-label">Rounds Won</div>
              </div>
              <div className="stat-item">
                <div className="stat-value">{stats.totalEarnings}</div>
                <div className="stat-label">Total Earnings</div>
              </div>
            </div>
          ) : (
            <div className="user-profile-no-stats">No statistics available.</div>
          )}
        </section>
      </div>
    </div>
  );
}
