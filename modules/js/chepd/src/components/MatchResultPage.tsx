import {useEffect, useCallback, useReducer} from "react";
import { useNavigate, useParams, useLocation } from "react-router";
import { api } from "../api.ts";
import type { MatchResult } from "../types.ts";

type State = {
    matchResult: MatchResult | null;
    loading : boolean;
    error: string | null;
};

type Action =
    | { type: "fetching" }
    | { type: "fetch-success"; matchResult: MatchResult}
    | { type: "fetch-error"; message: string }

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
                matchResult: action.matchResult,
                loading: false,
                error: null,
            }
        case "fetch-error":
            return {
                ...state,
                loading: false,
                error: action.message,
            }
    }
}

const initialState: State = {
    matchResult: null,
    loading: true,
    error: null,

}

export function MatchResultPage() {
    const navigate = useNavigate();
    const {id} = useParams();
    const location = useLocation();
    const [state, dispatch] = useReducer(reducer, initialState);

    const refreshMatchResult = useCallback(async () => {
        if (!id) return;
        try {
            const matchResultData = await api.getMatchResults(Number(id));
            dispatch({ type: "fetch-success", matchResult: matchResultData });
        } catch (e: unknown) {
            const message = e instanceof Error ? e.message : 'Failed to load match results';
            dispatch({ type: "fetch-error", message });
        }

    }, [id]);

    useEffect(() => {
        const initial = (location.state)?.matchResult as MatchResult | undefined;
        if (initial) {
            dispatch({ type: "fetch-success", matchResult: initial });
        } else {
            refreshMatchResult();
        }
    }, [location.state, refreshMatchResult]);


    if (state.loading) {
        return (
            <div className="card-container match-result-page">
                <div className="card match-result-card">
                    <h2 className="match-result-header">Match Results</h2>
                    <p className="match-result-sub">Loading match results...</p>
                    <div className="result-actions">
                        <button onClick={() => navigate('/lobbies')} className="primary">Skip</button>
                    </div>
                </div>
            </div>
        );
    }

    if (state.error) {
        return (
            <div className="card-container match-result-page">
                <div className="card match-result-card">
                    <h2 className="match-result-header">Match Results</h2>
                    <p className="match-result-sub">{state.error ?? 'Waiting for match results... (or skip)'}</p>
                    <div className="result-actions">
                        <button onClick={() => navigate('/lobbies')} className="primary">Skip</button>
                    </div>
                </div>
            </div>
        );
    }

    const medals: Record<number, string> = { 1: "🥇", 2: "🥈", 3: "🥉" };
    const positions = state.matchResult?.playerPositions ?? [];

    return (
        <div className="card-container match-result-page">
            <div className="card match-result-card">
                <div className="match-result-header-row">
                    <h2 className="match-result-header">Match Results</h2>
                    <div className="match-result-meta">
                        <div className="match-result-lobby">{state.matchResult?.match?.lobby?.name}</div>
                        <div className="match-result-round">Final Standings</div>
                    </div>
                </div>

                <ol className="player-list" aria-live="polite">
                    {positions.map((p: any) => {
                        const isWinner = p.position === 1;
                        return (
                            <li key={p.player.id} className={`player-row ${isWinner ? "player-winner" : ""}`}>
                                <div className="player-left">
                                    <span className="player-medal" aria-hidden>{medals[p.position] ?? ""}</span>
                                    <span className="player-name">{p.player.name}</span>
                                </div>
                                <div className="player-right">
                                    <span className="player-pos">#{p.position}</span>
                                    <span className="player-earnings">{p.earnings}🔘</span>
                                </div>
                            </li>
                        );
                    })}
                </ol>

                <div className="result-actions" style={{ marginTop: 16 }}>
                    <button onClick={() => navigate(`/lobbies`)} className="secondary">New Game</button>
                    <button onClick={() => navigate(`/`)} className="primary">Home</button>
                </div>
            </div>
        </div>
    );
}
