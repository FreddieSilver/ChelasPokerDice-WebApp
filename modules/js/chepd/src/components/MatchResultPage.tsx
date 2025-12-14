import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router";
import { useEventListener } from "../hooks/useEventListener";
import type {MatchResult} from "../types.ts";

export function MatchResultPage() {
    const location = useLocation();
    const navigate = useNavigate();

    const [matchResult, setMatchResult] = useState<MatchResult>(location.state?.matchResult ?? null);
    const lobbyId = location.state?.lobbyId ?? null;

    useEffect(() => {
        if (matchResult) return;
    }, [matchResult]);

    const handleSSE = (msg: any) => {
        if (msg.type === "MATCH_ENDED") {
            const data: MatchResult = msg.data?.matchResult;
            if (data) {
                setMatchResult(data);
            }
        }
    };

    useEventListener(lobbyId?.toString(), handleSSE as any);

    if (!matchResult) {
        return (
            <div className="card-container match-result-page">
                <div className="card match-result-card">
                    <h2 className="match-result-header">Match Results</h2>
                    <p className="match-result-sub">Waiting for match results... (or skip)</p>
                    <div className="result-actions">
                        <button onClick={() => navigate('/lobbies')} className="primary">Skip</button>
                    </div>
                </div>
            </div>
        );
    }

    const medals: Record<number, string> = { 1: "🥇", 2: "🥈", 3: "🥉" };
    const positions = matchResult.playerPositions ?? [];

    return (
        <div className="card-container match-result-page">
            <div className="card match-result-card">
                <div className="match-result-header-row">
                    <h2 className="match-result-header">Match Results</h2>
                    <div className="match-result-meta">
                        <div className="match-result-lobby">{matchResult.match?.lobby?.name}</div>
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
