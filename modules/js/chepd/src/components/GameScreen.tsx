import type {DiceFace, DiceRoll, Match, Round} from "../types";
import {useParams, useNavigate} from "react-router";
import {useCallback, useEffect, useReducer, useState} from "react";
import {api} from "../api.ts";
import {type SSEMessage, useEventListener} from "../hooks/useEventListener.ts";
import {useAuth} from "../AuthContext.tsx";

import aceFace from "../assets/ace_face.svg";
import kingFace from "../assets/king_face.svg";
import queenFace from "../assets/queen_face.svg";
import jackFace from "../assets/jack_face.svg";
import tenFace from "../assets/ten_face.svg";
import nineFace from "../assets/nine_face.svg";
import none from "../assets/NONE.svg";

const FACE_MAP: Record<DiceFace, string> = {
    ACE: aceFace,
    KING: kingFace,
    QUEEN: queenFace,
    JACK: jackFace,
    TEN: tenFace,
    NINE: nineFace,
    NONE: none,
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
    | { type: "player_rolled"; playerId: number; roll: DiceRoll }
    | { type: "update-round"; roundPartial: Partial<Round> };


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
        case "update-round": {
            const mergedRound: Round | null = state.round ? { ...state.round, ...action.roundPartial } as Round : (action.roundPartial as Round) ?? state.round;
            return {
                ...state,
                round: mergedRound,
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
    const {user, refreshUser} = useAuth();
    const [state, dispatch] = useReducer(reducer, initialState);
    const [showWinnerScreen, setShowWinnerScreen] = useState<boolean>(false);
    const [finishedRound, setFinishedRound] = useState<Round | null>(null);
    const [roundFinishedPending, setRoundFinishedPending] = useState<boolean>(false);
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
                if ((!roundData?.winner || roundData.winner.length === 0) && matchData.currentRound > 1) {
                    try {
                        const prev = await api.getRound(matchData.id, matchData.currentRound - 1);
                        if (prev?.winner && prev.winner.length > 0) {
                            // use the finished previous round as snapshot
                            setFinishedRound(prev);
                            dispatch({ type: "update-round", roundPartial: { winner: prev.winner } as Partial<Round> });
                            setShowWinnerScreen(true);
                            setRoundFinishedPending(false);
                        }
                    } catch (err) {
                        // not fatal
                    }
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

            if (!finishedRound) {
                setShowWinnerScreen(Boolean(roundData?.winner?.length));
            }

        } catch (error){
            console.error(error);
            dispatch(({ type: "fetch-error", message: "Failed to load match data." }));
        }
    }, [id, finishedRound]);

    const startNextRound = useCallback(async () => {
        if( !id || state.match?.lobby.owner.id !== user?.id) return;
        try{
            await api.startRound(Number(id), (state.match?.currentRound ?? 0) + 1);
            // refresh to pick up new match/round state after owner advanced
            await refreshGameData();
        }catch (error){
            console.error("Failed to start next round:", error);
        } finally {
            // hide winner screen when starting next round
            setShowWinnerScreen(false);
            setFinishedRound(null);
            setRoundFinishedPending(false);
        }
    }, [id, state, user, refreshGameData]);

    const endMatch = useCallback(async () => {
        if (!id || state.match?.lobby.owner.id !== user?.id) return;
        try {
            await api.endMatch(Number(id));
            navigate(`/matches/${id}/result`, { state: { lobbyId: state.match?.lobby.id } });
        } catch (error){
            console.error("Failed to end match:", error);
        } finally {
            // ensure UI flag is cleared
            setShowWinnerScreen(false);
            setFinishedRound(null);
            setRoundFinishedPending(false);
        }
    }, [id, state, user, navigate]);

    useEffect(() => {
        dispatch({ type: "fetching" });
        refreshGameData();
    }, [refreshGameData]);

    // make handler async so owner can await endRound and apply winners immediately
    const handleMessage = useCallback(async (msg: SSEMessage) => {
        console.log("SSE Event:", msg.type, msg.data);

        switch(msg.type){
            case "ROUND_STARTED":
                // a new round has started — refresh data
                refreshGameData();
                refreshUser();
                break;
            case "ROUND_ENDED":
                // The server sends the finished round. Don't immediately refresh full
                // game data (which already advanced match.currentRound) because that
                // would make the UI look like the next round already started. Instead
                // keep a snapshot of the finished round and show the winner UI. When
                // the owner presses Start Next Round / End Match we'll refresh.
                refreshUser();
                try {
                    const payloadRound: Round | undefined = msg.data?.Round as Round | undefined;
                    if (payloadRound) {
                        setFinishedRound(payloadRound);
                        // also update local round winner so components that read state.round see it
                        dispatch({ type: "update-round", roundPartial: { winner: payloadRound.winner } as Partial<Round> });
                        setShowWinnerScreen(true);
                        // clear any pending flag; we now have the definitive finished round
                        setRoundFinishedPending(false);
                    }
                } catch (err) {
                    console.warn('Failed to process ROUND_ENDED payload', err);
                }
                break;
            case "PLAYER_FINISHED_TURN":
                setHeldIndices([]);
                try {
                    const nextTurn = msg.data?.nextTurn;
                    dispatch({ type: 'turn_ended', nextTurn });

                    const finishedRoll: DiceRoll | undefined = msg.data?.DiceRoll ?? msg.data?.diceRoll ?? msg.data?.roll;
                    if (finishedRoll) {
                        const playerId: number | undefined = finishedRoll.turn?.player?.id;
                        if (playerId != null) {
                            dispatch({ type: 'player_rolled', playerId, roll: finishedRoll });
                        }
                    }

                    // If nextTurn is null the round finished. DON'T call endRound or
                    // refresh full game data here — the server will emit ROUND_ENDED
                    // with the finished round (winners). We rely on that event to
                    // show the winner UI so the client doesn't appear to have started
                    // the next round prematurely.
                    if (nextTurn === null) {
                        // Round finished locally — the server will emit ROUND_ENDED with winners.
                        // Mark pending so the owner can press an explicit End Round button.
                        setRoundFinishedPending(true);
                    } else {
                        // only refresh when round is still active
                        refreshGameData();
                    }
                } catch (err) {
                    console.warn('Failed to process PLAYER_FINISHED_TURN payload', err);
                }
                break;
            case "MATCH_ENDED":
                try {
                    const matchResult = msg.data?.matchResult;
                    const matchId = matchResult?.match?.id;
                    if (matchResult && matchId != null) {
                        navigate(`/matches/${matchId}/result`, { state: { matchResult } });
                    }
                } catch (err) {
                    console.warn('MATCH_ENDED handler failed:', err);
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
    }, [refreshGameData, refreshUser, user, state, navigate, id, endMatch]);

    // Owner-invoked endRound: calculates winners on server and returns the finished round.
    const endRound = useCallback(async () => {
        if (!id || state.match?.lobby.owner.id !== user?.id) return;
        try {
            const result: Round | null = await api.endRound(Number(id), state.round?.roundNumber || 0);
            if (result && (result.winner?.length ?? 0) > 0) {
                // apply the winners snapshot locally so owner sees results immediately
                setFinishedRound(result);
                dispatch({ type: "update-round", roundPartial: { winner: result.winner } as Partial<Round> });
                setShowWinnerScreen(true);
                setRoundFinishedPending(false);
            }
        } catch (err) {
            console.warn('Failed to call endRound:', err);
        }
    }, [id, state, user]);

    const lobbyId = state.match?.lobby?.id.toString();

    useEventListener(lobbyId, handleMessage);

    const {match, round, currentRoll} = state;

    const isOwner = Boolean(match?.lobby?.owner?.id === user?.id);
    const currentRoundNumber = match?.currentRound ?? 0;
    const totalRounds = match?.lobby?.rounds ?? 1;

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

    return (
        <div className="game-container">
            <div className="game-header">
                <div className="header-content">
                    <div className="game-info">
                        <h2 className="game-title">{match?.lobby.name}</h2>
                        <span className="game-status">
                        {match?.status} | Round {match?.currentRound}
                    </span>
                    </div>
                    <div style={{textAlign: 'right'}}>
                        <div style={{fontSize: '0.9rem', color: '#888'}}>Pot</div>
                        <div style={{fontSize: '1.2rem', color: '#ffd700'}}>{round?.totalAnte || 0}🔘</div>
                    </div>
                </div>
            </div>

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
                                        <img
                                            key={`${f}-${i}`}
                                            src={FACE_MAP[f]}
                                            alt={f}
                                            style={{
                                                width: '50px',
                                                height: '50px',
                                                filter: 'drop-shadow(0 2px 2px rgba(0,0,0,0.5))'
                                            }}
                                        />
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
                                            background: "transparent",
                                            border: "none",
                                            padding: 0,
                                            width: "110px",
                                            height: "110px",
                                            cursor: "pointer",
                                            transform: isHeld ? "translateY(-15px)" : "none",
                                            transition: "all 0.2s ease"
                                        }}
                                    >
                                        <img
                                            src={FACE_MAP[face]}
                                            alt={face}
                                            style={{
                                                width: "100%",
                                                height: "100%",
                                                filter: isHeld ? "drop-shadow(0 0 8px var(--color-primary))" : "none",
                                                border: isHeld ? "2px solid var(--color-primary)" : "2px solid transparent",
                                                borderRadius: "12px"
                                            }}
                                        />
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
            {/* If the owner is present and the round is finished locally but winners are not yet applied,
                show a button to explicitly end the round (compute winners). */}
            {isOwner && roundFinishedPending && !showWinnerScreen && (
                <div style={{ textAlign: 'center', marginTop: '1rem' }}>
                    <button className="btn btn-end-round primary" onClick={endRound}>
                        END ROUND (Compute winners)
                    </button>
                </div>
            )}
             {showWinnerScreen && ((finishedRound?.winner ?? round?.winner) ?? []).length > 0 && (
                <>
                    <div className="winner-banner">
                        <h2 className="winner-title">🎉 ROUND WINNER{(((finishedRound?.winner ?? round?.winner) ?? []).length ?? 0) > 1 ? "S" : ""}</h2>

                        {(((finishedRound?.winner ?? round?.winner) ?? []).length ?? 0) === 1 ? (
                            <>
                                <div className="winner-name">
                                    {(finishedRound?.winner ?? round?.winner)?.[0]?.name}
                                </div>
                                <div className="winner-prize">
                                    Wins {(finishedRound?.totalAnte ?? round?.totalAnte) ?? 0}🔘
                                </div>
                            </>
                        ) : (
                            <div className="multiple-winners">
                                <div className="winners-list">
                                    {(finishedRound?.winner ?? round?.winner)?.map((winner, index) => (
                                        <div key={winner.id} className="winner-item">
                                            <span className="winner-rank">{index + 1}.</span>
                                            <span className="winner-name-multiple">{winner.name}</span>
                                        </div>
                                    ))}
                                </div>
                                <div className="split-prize">
                                    Pot split
                                    between {(finishedRound?.winner ?? round?.winner)?.length} winner{(((finishedRound?.winner ?? round?.winner) ?? []).length ?? 0) > 1 ? 's' : ''}
                                </div>
                            </div>
                        )}
                    </div>
                    <div className="round-navigation">
                        <h3 className="round-completed">Round {finishedRound?.roundNumber ?? round?.roundNumber ?? currentRoundNumber} completed</h3>

                        {isOwner ? (
                            (() => {
                                const isFinal = currentRoundNumber >= totalRounds;
                                if (isFinal) {
                                    return (
                                        <div className="final-round">
                                            <p className="final-round-text">Final round completed!</p>
                                            <button
                                                className="btn btn-end-match"
                                                onClick={() => {
                                                    endMatch();
                                                    setShowWinnerScreen(false);
                                                    dispatch({ type: "update-round", roundPartial: { winner: [] } as Partial<Round> });
                                                }}
                                            >
                                                END MATCH & SEE RESULTS
                                            </button>
                                        </div>
                                    );
                                }
                                return (
                                    <div className="next-round">
                                        <p className="next-round-text">Ready for next round?</p>
                                        <button
                                            className="btn btn-next-round"
                                            onClick={() => {
                                                startNextRound();
                                                setShowWinnerScreen(false);
                                                dispatch({ type: "update-round", roundPartial: { winner: [] } as Partial<Round> });
                                            }}
                                        >
                                            START NEXT ROUND ({currentRoundNumber + 1}/{totalRounds})
                                        </button>
                                    </div>
                                );
                            })()
                        ) : (
                            <div className="owner-waiting" style={{padding: '1rem', color: '#ccc'}}>
                                <p>Waiting for the match owner to proceed to the next round or end the match.</p>
                            </div>
                        )}
                    </div>
                </>
            )}
        </div>
    );
}

