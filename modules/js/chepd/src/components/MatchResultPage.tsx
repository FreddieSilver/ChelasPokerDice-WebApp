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
            <div className="card-container">
                <div className="card">
                    <h2>Match Results</h2>
                    <p>Waiting for match results...</p>
                    <button onClick={() => navigate('/lobbies')} className="primary">Skip</button>
                </div>
            </div>
        );
    }

    return (
        <div className="card-container">
            <div className="card">
                <h2>Match Results - {matchResult.match?.lobby?.name} </h2>
                <ol>
                    {matchResult.playerPositions?.map((p: any) => (
                        <li key={p.player.id} style={{ marginBottom: "0.5rem" }}>
                            <strong>{p.player.name}</strong> — Position: {p.position} — Earnings: {p.earnings}🔘
                        </li>
                    ))}
                </ol>
                <div style={{ display: "flex", gap: "1rem", marginTop: "1rem" }}>
                    <button onClick={() => navigate(`/lobbies`)} className="secondary">New Game</button>
                    <button onClick={() => navigate(`/`)} className="primary">Home</button>
                </div>
            </div>
        </div>
    );
}
