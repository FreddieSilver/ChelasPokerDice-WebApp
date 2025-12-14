import type {DiceFace, DiceRoll, Match, Round} from "../types";
import {useParams, useNavigate} from "react-router";
import {useCallback, useEffect, useReducer, useState} from "react";
import {api} from "../api.ts";
import {type SSEMessage, useEventListener} from "../hooks/useEventListener.ts";
import {useAuth} from "../AuthContext.tsx";

const FACE_MAP: Record<DiceFace, string> = {
    ACE: "🅰️",
    KING: "🤴",
    QUEEN: "👸",
    JACK: "💂",
    TEN: "🔟",
    NINE: "9️⃣",
    NONE: " ",
};


type State = {
    match: Match | null;
    round: Round | null;
    currentRoll: DiceRoll | null;
    loading : boolean;
    error: string | null;
    lastRolls: Record<number, DiceRoll | null>;
};

type Action =
    | { type: "fetching" }
    | { type: "fetch-success"; match: Match; round: Round | null; lastRolls?: Record<number, DiceRoll | null> }
    | { type: "fetch-error"; message: string }
    | { type: "roll_success"; roll: DiceRoll }
    | { type: "turn_ended"; nextTurn?: number | null }
    | { type: "player_rolled"; playerId: number; roll: DiceRoll };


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
                round: action.round,
                loading: false,
                error: null,
                // Use the fresh lastRolls provided by the fetch rather than merging with existing state
                lastRolls: action.lastRolls ?? {},
                currentRoll: state.round?.roundNumber === action.round?.roundNumber ? state.currentRoll : null,
            }
        case "fetch-error":
            return {
                ...state,
                loading: false,
                error: action.message,
            }
        case "roll_success":
            return {
                ...state,
                currentRoll: action.roll,
            }
        case "turn_ended":
            // If the next turn is provided, update the round's currentTurn immediately so the UI reflects the next player.
            return {
                ...state,
                currentRoll: null,
                round: state.round ? { ...state.round, currentTurn: action.nextTurn ?? state.round.currentTurn } : state.round,
            };
        case "player_rolled": {
            const updated = { ...state.lastRolls };
            updated[action.playerId] = action.roll;
            return {
                ...state,
                lastRolls: updated,
            };
        }
        default:
            return state;
    }
}

const initialState: State = {
    match: null,
    round: null,
    currentRoll: null,
    loading: true,
    error: null,
    lastRolls: {},
}

export function GameScreen() {
    const {id} = useParams();
    const navigate = useNavigate();
    const {user, refreshUser} = useAuth(); // get refreshUser
    const [state, dispatch] = useReducer(reducer, initialState);

    const [heldIndices, setHeldIndices] = useState<number[]>([]);
    const [isRolling, setIsRolling] = useState(false);

    const refreshGameData = useCallback(async () => {
        if (!id) return;
        try {
            const matchData =  await api.getMatch(Number(id));

            let roundData: Round | null = null;
            let lastRolls: Record<number, DiceRoll | null> = {};
            if (matchData.currentRound > 0) {
                roundData = await api.getRound(matchData.id, matchData.currentRound);

                try {
                    const allRolls = await api.getAllTurnDice(matchData.id, matchData.currentRound);
                    for (const r of allRolls || []) {
                        const playerId: number | undefined = r.turn?.player?.id;
                         if (playerId != null) {
                            lastRolls[playerId] = r;
                        }
                    }
                } catch (err) {
                    console.warn("Failed to load all turn dice:", err);
                }
            }
            dispatch(
                {
                   type: "fetch-success",
                   match: matchData,
                     round: roundData,
                     lastRolls
                });
            setHeldIndices([]);

        } catch (error){
            console.error(error);
            dispatch(({ type: "fetch-error", message: "Failed to load match data." }));
        }
    }, [id]);

    const endRound = useCallback(async () => {
        console.log(state.match);
        // only allow ending if we have an id and the current user is the lobby owner
        if (!id || state.match?.lobby.owner.id !== user?.id) return;
        try {
            await api.endRound(Number(id), state.round?.roundNumber || 0);
        } catch (error){
            console.error("Failed to end match:", error);
        }
    }, [id, state, user]);

    const endMatch = useCallback(async () => {
        // only allow ending if we have an id and the current user is the lobby owner
        if (!id || state.match?.lobby.owner.id !== user?.id) return;
        try {
            await api.endMatch(Number(id));
            // navigate to results page; the actual MatchResult will arrive via SSE and be consumed by the results page
            navigate(`/matches/${id}/result`, { state: { lobbyId: state.match?.lobby.id } });
        } catch (error){
            console.error("Failed to end match:", error);
        }
    }, [id, state, user, navigate]);

    useEffect(() => {
        dispatch({ type: "fetching" });
        refreshGameData();
    }, [refreshGameData]);

    const handleMessage = useCallback((msg: SSEMessage) => {
        console.log("SSE Event:", msg.type, msg.data);

        switch(msg.type){
            case "ROUND_STARTED":
            case "ROUND_ENDED":
                refreshGameData();
                refreshUser(); // update user balance
                if(state.match?.currentRound ?? msg.data.Round.match.currentRound >= (state.match?.lobby?.rounds || 0)){
                    endMatch();
                }
                break;
            case "PLAYER_FINISHED_TURN":
                setHeldIndices([]);
                try {
                    const nextTurn = msg.data?.nextTurn;
                    // update UI immediately with the next turn, even before the full refresh completes
                    dispatch({ type: 'turn_ended', nextTurn });

                    // If the event includes the finished DiceRoll, update that player's last roll immediately
                    const finishedRoll: DiceRoll | undefined = msg.data?.DiceRoll ?? msg.data?.diceRoll ?? msg.data?.roll;
                    if (finishedRoll) {
                        const playerId: number | undefined = finishedRoll.turn?.player?.id;
                        if (playerId != null) {
                            dispatch({ type: 'player_rolled', playerId, roll: finishedRoll });
                        }
                    }

                    if (nextTurn === null) {
                        endRound();
                    }
                } catch (err) {
                    console.warn('Failed to process PLAYER_FINISHED_TURN payload', err);
                }
                // Always refresh to ensure complete state is in sync
                refreshGameData();
                break;
            case "MATCH_ENDED":
                try {
                    const matchResult = msg.data?.matchResult;
                    const matchId = matchResult?.match?.id;
                    if (matchResult && matchId != null) {
                        navigate(`/matches/${matchId}/result`, { state: { matchResult } });
                    }
                } catch (err) {
                }
                refreshGameData();
                break;
            case "PLAYER_ROLLED": {
                try {
                    const payload: any = msg.data ?? {};
                    const diceRoll: DiceRoll = payload.DiceRoll as DiceRoll;
                    if (!diceRoll) {
                        break;
                    }
                    const playerId: number | undefined = diceRoll.turn?.player?.id;
                    if (playerId == null) {
                        break;
                    }
                    dispatch({ type: 'player_rolled', playerId, roll: diceRoll });

                    if (playerId === user?.id) {
                        dispatch({ type: 'roll_success', roll: diceRoll });
                    }
                } catch (err) {
                    console.warn('Failed to process PLAYER_ROLLED payload', err);
                }
                break;
            }
            default:
                break;
        }
    }, [refreshGameData, refreshUser, endRound, user, state, navigate, id, endMatch]);

    const lobbyId = state.match?.lobby?.id.toString();

    useEventListener(lobbyId, handleMessage);

    const {match, round, currentRoll} = state;

    const myPlayerIndex = round?.roundPlayers.findIndex(p => p.id === user?.id) ?? -1;
    const myTurnNumber = myPlayerIndex + 1

    const isMyTurn = round?.currentTurn === myTurnNumber;

    const currentFaces = currentRoll?.faces || [];

    const toggleHold = (index: number) => {
        if (!currentRoll) return;
        if (heldIndices.includes(index)) {
            setHeldIndices(heldIndices.filter(i => i !== index));
        } else {
            setHeldIndices([...heldIndices, index]);
        }
    };

    const handleRoll = async () => {
        if (!round || !isMyTurn || !match) return;
        setIsRolling(true);
        try {
            const facesToKeep = heldIndices.map(i => currentFaces[i]);

            const result = await api.playerTurn(
                match.id,
                round.roundNumber,
                myTurnNumber,
                facesToKeep
            );

            dispatch({ type: "roll_success", roll: result });
            if (user?.id != null) {
                dispatch({ type: "player_rolled", playerId: user.id, roll: result });
            }
            setHeldIndices([]);
        }catch (error){
            console.error("Roll failed:", error);
            alert("ERROR")
        }finally {
            setIsRolling(false);
        }
    }

    if (state.loading) return <div className="lobby-list-loading" >Loading Match...</div>;
    if (state.error || !state.match) return <div className="lobby-list-error" >{state.error || "Match not found."}</div>;

    return(
        <div className="card-container">
            <div className="lobby-list-header">
                <div style={{width: '100%', display: 'flex', justifyContent: 'space-between'}}>
                    <div>
                        <h2>{match?.lobby.name}</h2>
                        <span style={{ color: 'var(--color-primary)', fontWeight: 'bold' }}>
                            {match?.status} | Round {match?.currentRound}
                        </span>
                    </div>
                    <div style={{textAlign: 'right'}}>
                        <div style={{fontSize: '0.9rem', color: '#888'}}>Pot</div>
                        <div style={{fontSize: '1.2rem', color: '#ffd700'}}>{round?.totalAnte || 0}🔘</div>
                    </div>
                </div>
            </div>
            {round && (
                <div style={{ textAlign: "center", margin: "1rem 0", padding: "0.5rem", background: "#333", borderRadius: "8px" }}>
                    {/*Current Turn: <strong>Player {round?.currentTurn}</strong>*/}
                    {isMyTurn ? <span style={{color: "#4caf50", marginLeft: "10px"}}>(YOU)</span> : ""}
                </div>
            )}
            <div className="lobby-list-grid" style={{ marginTop: '2rem' }}>
                {round?.roundPlayers.map((player, index) => {
                    const isMe = player.id === user?.id;
                    const isPlayerTurn = (index + 1) === round.currentTurn;

                    const lastRoll: DiceRoll | null | undefined = state.lastRolls ? state.lastRolls[player.id] : null;

                    return (
                        <div key={player.id} className="lobby-list-card"
                             style={{
                                 borderColor: isPlayerTurn ? 'var(--color-primary)' : 'var(--color-border)',
                                 opacity: isPlayerTurn ? 1 : 0.7
                             }}>
                            <h3>{player.name} {isMe && "(Me)"}</h3>
                            <div style={{marginBottom: '0.5rem'}}>Balance: {player.balance}</div>

                            {((lastRoll?.faces?.length ?? 0) > 0) ? (
                                <div style={{display: 'flex', gap: '0.25rem', justifyContent: 'center', marginBottom: '0.5rem'}}>
                                    {lastRoll?.faces?.map((f: DiceFace, i: number) => (
                                        <div key={`${f}-${i}`} style={{fontSize: '1.5rem'}}>{FACE_MAP[f]}</div>
                                    ))}
                                </div>
                            ) : (
                                <div style={{color: '#888', marginBottom: '0.5rem'}}>No roll yet</div>
                            )}

                            {isPlayerTurn && <div style={{color: 'var(--color-primary)'}}>Rolling...</div>}
                        </div>
                    );
                })}
            </div>

            {isMyTurn && (
                <div style={{ marginTop: "3rem", padding: "2rem", background: "rgba(0,0,0,0.2)", borderRadius: "16px", border: "1px solid #444", textAlign: "center" }}>
                    <h3>Your Turn</h3>

                    <div style={{ display: "flex", justifyContent: "center", gap: "1rem", margin: "2rem 0" }}>
                        {currentFaces.length > 0 ? (
                            currentFaces.map((face, index) => {
                                const isHeld = heldIndices.includes(index);
                                return (
                                    <button
                                        key={`${face}-${index}`}
                                        onClick={() => toggleHold(index)}
                                        style={{
                                            fontSize: "3rem",
                                            background: isHeld ? "var(--color-primary)" : "#2a2a2a",
                                            border: isHeld ? "2px solid white" : "2px solid #555",
                                            borderRadius: "12px",
                                            width: "80px",
                                            height: "80px",
                                            cursor: "pointer",
                                            transition: "all 0.1s"
                                        }}
                                    >
                                        {FACE_MAP[face]}
                                    </button>
                                );
                            })
                        ) : (

                            [1,2,3,4,5].map(i => (
                                <div key={`placeholder-${i}`} style={{ width: "80px", height: "80px", border: "2px dashed #555", borderRadius: "12px", display: "flex", alignItems: "center", justifyContent: "center", fontSize: "2rem", opacity: 0.5 }}>
                                     🎲
                                 </div>
                             ))
                         )}
                    </div>

                    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: "1rem" }}>
                        <p style={{color: "#aaa", fontSize: "0.9rem"}}>
                            {currentFaces.length === 0
                                ? "Click Roll to start your turn."
                                : "Click dice to KEEP them, then roll again."}
                        </p>

                        <button
                            className="primary"
                            style={{ padding: "1rem 4rem", fontSize: "1.2rem" }}
                            onClick={handleRoll}
                            disabled={isRolling}
                        >
                            {isRolling ? "Rolling..." : "ROLL DICE"}
                        </button>
                    </div>
                </div>
            )}

            {!isMyTurn && match?.status === "PARTICIPATION" && (
                <div style={{ marginTop: "3rem", textAlign: "center", color: "#888" }}>
                    Waiting for opponent to finish their turn...
                </div>
            )}
        </div>
    );
}

