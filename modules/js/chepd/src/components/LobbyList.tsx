import { Link } from "react-router";
import type { Lobby } from "../types";
import { useFetch } from "../hooks/useFetch";
import "../styles/App.css";

export function LobbyList() {
  const state = useFetch<Lobby[]>("/lobbies");

  if (state.type === "begin" || state.type === "loading") {
    return <div className="lobby-list-loading">Loading Lobbies...</div>;
  }

  if (state.type === "error") {
    return <div className="lobby-list-error">{state.error.message}</div>;
  }

  const lobbies = state.payload;

  return (
    <div className="lobby-list-container">
      <h2>All Lobbies</h2>
      {lobbies.length === 0 ? (
        <p className="lobby-list-empty">
          No lobbies found. Create one to get started!
        </p>
      ) : (
        <div className="lobby-list-grid">
          {lobbies.map((lobby) => (
            <Link
              key={lobby.id}
              to={`/events/${lobby.id}`}
              className="lobby-list-link"
            >
              <div className="lobby-list-card">
                <h3>{lobby.name}</h3>
                <p>{lobby.description}</p>
                <div className="lobby-list-card-meta">
                  <span>Organizer: {lobby.owner.name}</span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
