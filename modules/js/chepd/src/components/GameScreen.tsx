import type {Match} from "../types";
import {useParams} from "react-router";
import {useCallback, useEffect, useReducer} from "react";
import {api} from "../api.ts";
import {type SSEMessage, useEventListener} from "../hooks/useEventListener.ts";


type State = {
    match: Match | null;
    loading : boolean;
    error: string | null;
};

type Action =
    | { type: "fetching" }
    | { type: "fetch-success"; match: Match }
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
                match: action.match,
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
    match: null,
    loading: true,
    error: null,
}

export function GameScreen() {
    const {id} = useParams();
    const [state, dispatch] = useReducer(reducer, initialState);

    const refreshMatch = useCallback(async () => {
        if (!id) return;
        try{
            const data = await api.getMatch(Number(id))
            dispatch({ type: "fetch-success", match: data });
        }catch (err){
            console.error(err);
            dispatch({ type: "fetch-error", message: "Failed to load match." });
        }
    }, [id]);

    useEffect(() => {
        dispatch({ type: "fetching" });
        refreshMatch();
    }, [refreshMatch]);

    const handleMessage = useCallback((msg: SSEMessage) => {
        console.log("SSE Event:", msg.type, msg.data);

        switch(msg.type){
            case "ROUND_STARTED":
            case "PLAYER_ROLLED":
            case "ROUND_ENDED":
            case "MATCH_ENDED":
                refreshMatch();
                break;
            default:
                break;
        }
    }, [refreshMatch]);

    const lobbyId = state.match?.lobby?.id.toString();

    useEventListener(lobbyId, handleMessage);

    if (state.loading) return <div className="lobby-list-loading" >Loading Match...</div>;
    if (state.error || !state.match) return <div className="lobby-list-error" >{state.error || "Match not found."}</div>;

    const {match} = state;
    const isParticipation = match.status === "PARTICIPATION";

    return(
        <div className="card-container">
            <div className="lobby-list-header" style={{ flexDirection: 'column', alignItems: 'flex-start', gap: '0.5rem' }}>
                <div style={{display: 'flex', justifyContent: 'space-between', width: '100%'}}>
                    <h2>{match.lobby.name}</h2>
                    <span className="meta-badge" style={{ fontSize: '1.2em' }}>
                        Round {match.currentRound} / {match.lobby.rounds}
                    </span>
                </div>
                <div style={{ color: 'var(--color-primary)', fontWeight: 'bold' }}>
                    Status: {match.status}
                </div>
            </div>

            <div className="lobby-list-grid" style={{ marginTop: '2rem' }}>
                {match.lobby.players.map(player => (
                    <div key={player.id} className="lobby-list-card" style={{ textAlign: 'center' }}>
                        <h3>{player.name}</h3>
                        <p style={{ fontSize: '2rem', margin: '1rem 0' }}>
                            🎲
                        </p>
                        <div style={{
                            padding: '0.5rem',
                            background: 'var(--color-bg)',
                            borderRadius: 'var(--radius-sm)',
                            border: '1px solid var(--color-border)'
                        }}>
                            Balance: {player.balance}
                        </div>
                    </div>
                ))}
            </div>
            <div style={{ marginTop: '3rem', textAlign: 'center' }}>
                {isParticipation ? (
                    <button
                        className="primary"
                        style={{ padding: '1rem 3rem', fontSize: '1.2rem' }}
                        onClick={() => {}}
                    >
                        ROLL DICE 🎲
                    </button>
                ) : (
                    <div style={{ color: 'var(--color-text-muted)' }}>
                        Waiting for round results...
                    </div>
                )}
            </div>
        </div>
    );
}