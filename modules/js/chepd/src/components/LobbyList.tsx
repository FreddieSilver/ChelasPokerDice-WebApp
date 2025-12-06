import { Link } from "react-router";
import type {Lobby} from "../types";
import { api } from "../api";
import "../styles/App.css";
import {useEffect, useReducer} from "react";

type State = {
    lobbies: Lobby[];
    loading: boolean;
    error: string | null;
}

type Action =
    | { type: "fetching"}
    | { type: "fetch-success"; lobbies: Lobby[] }
    | { type: "fetch-error"; message: string };


function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "fetching":
            return {
                ...state,
                loading: true,
                error: null,
            };
        case "fetch-success":
            return {
                ...state,
                lobbies: action.lobbies,
                loading: false,
                error: null,
            }
        case "fetch-error":
            return {
                ...state,
                loading: false,
                error: action.message,
            };
        default:
            return state;
    }
}

const initialState: State = {
    lobbies: [],
    loading: true,
    error: null,
}

export default function LobbyList() {
    const [state, dispatch] = useReducer(reducer, initialState);

  useEffect(() => {
    const fetchLobbies = async () => {
        dispatch({ type: "fetching" });
        try {
            const data = await api.getAllLobbies();
            dispatch({ type: "fetch-success", lobbies: data });
         } catch (err) {
            console.error("Failed to fetch lobbies:", err);
            dispatch({ type: "fetch-error", message: "Failed to load lobbies." });
        }
    };

    fetchLobbies();
  }, []);

  if (state.loading) {
    return <div className="lobby-list-loading">Loading Lobbies...</div>;
  }

  if (state.error) {
    return <div className="lobby-list-error">{state.error}</div>;
  }

  return (
      <div className="lobby-list-container">
          <div className="lobby-list-header">
              <h2>All Lobbies</h2>
              <Link to="/lobbies/create" className="btn-create">
                  <span>+</span> Create Lobby
              </Link>
          </div>
        {state.lobbies.length === 0 ? (
            <p className="lobby-list-empty">
              No lobbies found. Create one to get started!
            </p>
        ) : (
            <div className="lobby-list-grid">
              {state.lobbies.map((lobby) => (
                  <Link
                      key={lobby.id}
                      to={`/lobbies/${lobby.id}`}
                      className="lobby-list-link"
                  >
                    <div className="lobby-list-card">
                      <h3>{lobby.name.name}</h3>
                      <p>{lobby.description.description}</p>
                      <div className="lobby-list-card-meta">
                        <span>Owner: {lobby.owner.name.name}</span>
                      </div>
                    </div>
                  </Link>
              ))}
            </div>
        )}
      </div>
  );
}