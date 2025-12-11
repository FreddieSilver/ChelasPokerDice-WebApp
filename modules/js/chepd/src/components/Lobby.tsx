import { api } from "../api";
import {useCallback, useEffect, useReducer} from "react";
import { useParams, Link, useNavigate } from "react-router";
import type { Lobby } from "../types";
import "../styles/App.css";
import {useAuth} from "../AuthContext.tsx";
import {useEventListener, type SSEMessage} from "../hooks/useEventListener.ts";

type State = {
    lobby: Lobby | null;
    loading: boolean;
    error: string | null;
}

type Action =
    | { type: "fetching" }
    | { type: "fetch-success"; lobby: Lobby }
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
                lobby: action.lobby,
                loading: false,
                error: null,
            }
        case "fetch-error":
            return {
                ...state,
                loading: false,
                error: action.message,
            }
        default:
            return state;
            }
}

const initialState: State = {
    lobby: null,
    loading: true,
    error: null,
}

export default function Lobby() {
    const { user } = useAuth();
    const { id } = useParams();
    const navigate = useNavigate();
    const [state, dispatch] = useReducer(reducer, initialState);

    const joinLobby = useCallback(async () => {
        if (!id) return;
        try {
            await api.joinLobby(Number(id));
            await refreshLobby();
        } catch (err) {
            console.error("Failed to join lobby:", err);
        }
    }, [id]);

    const deleteLobby = useCallback(async () => {
        if (!id) return;
        try {
            await api.deleteLobby(Number(id));
            navigate("/lobbies");
        } catch (err) {
            console.error("Failed to delete lobby:", err);
        }
    }, [id, navigate]);


    const refreshLobby = useCallback(async () => {
        if (!id) return;
        try {
            const data = await api.getLobbyDetails(Number(id));
            dispatch({ type: "fetch-success", lobby: data });
        } catch (err) {
            console.error("Failed to refresh lobby:", err);
        }
    }, [id]);

    // Start a match (owner) and navigate to the game screen using returned match id
    const startMatch = useCallback(async () => {
        if (!id) return;
        try {
            const match = await api.startMatch(Number(id));
            if (match && (match as any).id) {
                navigate(`/game/${(match as any).id}`);
            } else {
                // fallback: refresh lobby if no match id returned
                await refreshLobby();
            }
        } catch (err) {
            console.error("Failed to start match:", err);
        }
    }, [id, navigate, refreshLobby]);

    const leaveLobby = useCallback(async () => {
        if (!id) return;
        try {
            await api.leaveLobby(Number(id));
            navigate("/lobbies");
        } catch (err) {
            console.error("Failed to leave lobby:", err);
        }
    }, [id, navigate]);

    useEffect(() => {
        dispatch({ type: "fetching" });
        refreshLobby().catch(() =>
            dispatch({ type: "fetch-error", message: "Failed to load lobby" })
        );
    }, [refreshLobby]);

    const handleMessage = useCallback((msg: SSEMessage) => {
        console.log("SSE Event:", msg.type, msg.data);

        switch (msg.type) {
            case "LOBBY_DELETED":
                dispatch({ type: "fetch-error", message: "The owner has closed this lobby." });
                break;
            case "PLAYER_JOINED":
            case "PLAYER_LEFT":
                if (msg.data?.Lobby) {
                    dispatch({ type: "fetch-success", lobby: msg.data.Lobby });
                } else {
                    refreshLobby();
                }
                break;
            case "MATCH_STARTED":
                // if match info is sent via SSE, navigate players to the game screen
                if (msg.data?.Match && (msg.data.Match as any).id) {
                    navigate(`/game/${(msg.data.Match as any).id}`);
                } else {
                    // otherwise refresh lobby to update state
                    refreshLobby();
                }
                break;
            default:
                break;
        }
    }, [refreshLobby, navigate]);

    useEventListener(id, handleMessage);

    if (state.loading) {
        return <div className="lobby-list-loading">Loading Lobby...</div>;
    }

    if (state.error || !state.lobby) {
        return(
        <div className="lobby-list-error">
            {state.error || "Lobby not found"}
            <br />
            <Link to="/lobbies">Return to List</Link>
        </div>);

    }

    const isOwner = user?.id === state.lobby.owner.id;
    const isJoined = state.lobby.players.some((p) => p.id === user?.id);


    return (
        <div className="card-container">
            <div style={{ marginBottom: "1rem" }}>
                <Link to="/lobbies" className="nav-link">
                    ← Back to Lobbies
                </Link>
            </div>

            <div className="card">
                <div style={{ borderBottom: "1px solid var(--color-border)", paddingBottom: "1rem", marginBottom: "1rem" }}>
                    <h1 style={{ marginBottom: "0.5rem" }}>{state.lobby.name}</h1>
                    <p style={{ color: "var(--color-text-muted)" }}>{state.lobby.description}</p>
                </div>
                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "2rem", marginBottom: "2rem" }}>
                    <div>
                        <h3>Game Settings</h3>
                        <ul style={{ listStyle: "none", padding: 0, lineHeight: "2" }}>
                            <li><strong>Rounds:</strong> {state.lobby.rounds}</li>
                            <li><strong>Time per Round:</strong> {state.lobby.timePerRound}s</li>
                            <li><strong>Max Players:</strong> {state.lobby.expectedUsers}</li>
                            <li><strong>Host:</strong> {state.lobby.owner.name}</li>
                        </ul>
                    </div>

                    <div>
                        <h3>Players ({state.lobby.players.length}/{state.lobby.expectedUsers})</h3>
                        <div style={{ display: "flex", flexDirection: "column", gap: "0.5rem" }}>
                            {state.lobby.players.map((player) => (
                                <div
                                    key={player.id}
                                    style={{
                                        padding: "0.5rem",
                                        backgroundColor: "var(--color-bg)",
                                        borderRadius: "var(--radius-sm)",
                                        border: "1px solid var(--color-border)",
                                        display: "flex",
                                        justifyContent: "space-between"
                                    }}
                                >
                                    <span>{player.name}</span>
                                    {player.id === state.lobby?.owner.id &&
                                        <span style={{fontSize: '0.8em', color: 'var(--color-primary)'}}>
                                            HOST
                                        </span>}
                                </div>
                            ))}
                        </div>
                    </div>
                </div>
                <div style={{display: "flex", gap: "1rem"}}>
                    {isOwner ? (
                        <>
                            <button
                                className="primary"
                                style={{flex: 1}}
                                onClick={startMatch}
                            >
                                Start Game
                            </button>
                            <button
                                className="danger"
                                style={{minWidth: "8rem"}}
                                onClick={deleteLobby}
                            >
                                Delete Lobby
                            </button>
                        </>
                    ) : isJoined ? (
                        <button
                            className="secondary"
                            style={{flex: 1}}
                            onClick={leaveLobby}
                        >
                            Leave Lobby
                        </button>
                    ) : (
                        <button
                            className="primary"
                            style={{flex: 1}}
                            onClick={joinLobby}
                        >
                            Join Lobby
                        </button>
                    )}
                </div>
            </div>
        </div>
    );

}