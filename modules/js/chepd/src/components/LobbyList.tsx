import { Link } from "react-router";
import type {Lobby} from "../types";
import { api } from "../api";
import "../styles/App.css";
import {useEffect, useState} from "react";

export function LobbyList() {
  const [lobbies, setLobbies] = useState<Lobby[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchLobbies = async () => {
      try {
        const data = await api.getAllLobbies();
        setLobbies(data);
      } catch (err) {
          console.error("Failed to fetch lobbies:", err);
          setError("Failed to load lobbies.");
      } finally {
        setLoading(false);
      }
    };

    fetchLobbies();
  }, []);

  if (loading) {
    return <div className="lobby-list-loading">Loading Lobbies...</div>;
  }

  if (error) {
    return <div className="lobby-list-error">{error}</div>;
  }

  return (
      <div className="lobby-list-container">
          <div className="lobby-list-header">
              <h2>All Lobbies</h2>
              <Link to="/lobbies/create" className="btn-create">
                  <span>+</span> Create Lobby
              </Link>
          </div>
        {lobbies.length === 0 ? (
            <p className="lobby-list-empty">
              No lobbies found. Create one to get started!
            </p>
        ) : (
            <div className="lobby-list-grid">
              {lobbies.map((lobby) => (
                  <Link
                      key={lobby.id}
                      to={`/lobbies/${lobby.id}`}
                      className="lobby-list-link"
                  >
                    <div className="lobby-list-card">
                      <h3>{lobby.name.name}</h3>
                      <p>{lobby.description.description}</p>
                      <div className="lobby-list-card-meta">
                        <span>Organizer: {lobby.owner.name.name}</span>
                      </div>
                    </div>
                  </Link>
              ))}
            </div>
        )}
      </div>
  );
}