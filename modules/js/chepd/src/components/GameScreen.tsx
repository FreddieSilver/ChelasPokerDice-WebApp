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
    const [heldIndices, setHeldIndices] = useState<number[]>([]);
    const [isFetching, setIsFetching] = useState(false);
    const FACE_ORDER: DiceFace[] = ["ACE","KING","QUEEN","JACK","TEN","NINE","NONE"];

    const refreshGameData = useCallback(async () => {
        if (!id) return;
        try {
            const matchData =  await api.getMatch(Number(id));

            let roundData: Round | null = null;
            let lastRolls: Record<number, DiceRoll | null> = {};
            if (matchData.currentRound > 0) {
                roundData = await api.getRound(matchData.id, matchData.currentRound);
                if (roundData.roundPlayers.length === 0 && matchData.currentRound > 1) {
                    matchData.currentRound -= 1;
                    roundData = await api.getRound(matchData.id, matchData.currentRound);
                }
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

    const startNextRound = useCallback(async () => {
        if( !id || state.match?.lobby.owner.id !== user?.id) return;
        setIsFetching(true);
        try{
            const current = (state.round?.roundPlayers.length ?? 0) === 0 ? 0 : state.round?.roundNumber ?? 0;
            await api.startRound(Number(id), current + 1);
        }catch (error){
            console.error("Failed to start next round:", error);
        }finally {
            setIsFetching(false);
        }
    }, [id, state, user, refreshGameData]);

    const endMatch = useCallback(async () => {
        if (!id || state.match?.lobby.owner.id !== user?.id) return;
        setIsFetching(true);
        try {
            await api.endMatch(Number(id));
        } catch (error){
            console.error("Failed to end match:", error);
        } finally {
            setIsFetching(false);
        }
        setHeldIndices([]);
    }, [id, state, user, navigate]);

    useEffect(() => {
        dispatch({ type: "fetching" });
        refreshGameData();
    }, [refreshGameData]);

    const handleMessage = useCallback(async (msg: SSEMessage) => {
        console.log("SSE Event:", msg.type, msg.data);

        switch(msg.type){
            case "ROUND_STARTED":
                await refreshUser();
                break;
            case "ROUND_ENDED":
                try{
                    const round = msg.data.Round as Round
                    dispatch(
                        {
                            type: "fetch-success",
                            match: state.match as Match,
                            round: round
                        });
                } catch{
                    console.warn('ROUND_ENDED handler failed');
                }
                await refreshUser()
                break;
            case "PLAYER_FINISHED_TURN":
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

                    if (nextTurn === null && state.match?.lobby.owner.id === user?.id) {
                        await endRound();
                    } else {
                        await refreshGameData();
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
                    await refreshGameData();
                }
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

    const endRound = useCallback(async () => {
        if (!id) return;
        try {
            const result: Round  = await api.endRound(Number(id), state.round?.roundNumber as number);
            dispatch(
                {
                    type: "fetch-success",
                    match: state.match as Match,
                    round: result
                });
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
    const isFinal = currentRoundNumber >= totalRounds;

    const isMyTurn = round?.currentTurn === myTurnNumber;

    const currentFaces = currentRoll?.faces.slice().sort((a, b) => FACE_ORDER.indexOf(a) - FACE_ORDER.indexOf(b)) || [];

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
        setIsFetching(true);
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
            setIsFetching(false);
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
                    <div className="game-pot">
                        <div className="game-pot-label">Pot</div>
                        <div className="game-pot-amount">{round?.totalAnte || 0}🔘</div>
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
                                    {lastRoll?.faces?.slice().sort((a, b) => FACE_ORDER.indexOf(a) - FACE_ORDER.indexOf(b)).map((f: DiceFace, i: number) => (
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
                            disabled={isFetching}
                        >
                            {isFetching ? "Rolling..." : "ROLL DICE"}
                        </button>
                    </div>
                </div>
            )}
            {((state.round?.winner?.length ?? 1) === 0 && (state.round?.roundPlayers.length ?? 0) !== 0 && ((state.round?.currentTurn ?? 0) > (state.round?.roundPlayers?.length ?? 0))) && (
                <div className="round-waiting-winners">
                    <h2 className="waiting-winners-title">Determining Winners...</h2>
                    <p className="waiting-winners-text">Please wait while the round winners are being calculated.</p>
                </div>
            )}
            {((state.round?.roundPlayers.length ?? 1) === 0 && (
                    isOwner ? (
                        <div className="round-waiting">
                            <h2 className="waiting-winners-title">Start the first Round</h2>
                            <p className="waiting-winners-text">Start the round when ready to let players roll the dice.</p>
                            <div style={{ marginTop: '1rem' }}>
                                <button
                                    className="btn btn-start-round"
                                    onClick={startNextRound}
                                    disabled={isFetching}
                                >
                                    {isFetching ? "Starting Round..." : "START ROUND"}
                                </button>
                            </div>
                        </div>
                    ) : (
                        <div className="round-waiting-winners">
                            <h2 className="waiting-winners-title">Waiting for owner to start round</h2>
                            <p className="waiting-winners-text">Waiting for the match owner to start the next round.</p>
                        </div>
                    )
                ))}
             {((state.round?.winner?.length ?? 0) > 0) && (
                <>
                    <div className="winner-banner">
                        <h2 className="winner-title">ROUND WINNER{((state.round?.winner?.length ?? 0) > 1) ? "S" : ""}</h2>

                        {(((state.round?.winner ?? round?.winner) ?? []).length ?? 0) === 1 ? (
                            <>
                                <div className="winner-name">
                                    {(state.round?.winner ?? round?.winner)?.[0]?.user.name}
                                </div>
                                <div className="winner-name">
                                    Got {(state.round?.winner ?? round?.winner)?.[0]?.hand}
                                </div>
                                <div className="winner-prize">
                                    Wins {(state.round?.totalAnte ?? round?.totalAnte) ?? 0}🔘
                                </div>
                            </>
                        ) : (
                            <div className="multiple-winners">
                                <div className="winners-list">
                                    {(state.round?.winner ?? round?.winner)?.map((winner) => (
                                        <div key={winner.user.id} className="winner-item">
                                            {<span className="winner-name-multiple">{winner.user.name}</span>}
                                        </div>
                                    ))}
                                </div>
                                <div className="split-prize">
                                    Pot split
                                    between {(state.round?.winner ?? round?.winner)?.length} winner{(((state.round?.winner ?? round?.winner) ?? []).length ?? 0) > 1 ? 's' : ''}
                                </div>
                            </div>
                        )}
                    </div>
                    <div className="round-navigation">
                        <h3 className="round-completed">Round {state.round?.roundNumber ?? round?.roundNumber ?? currentRoundNumber} completed</h3>

                        {isOwner ? (
                            (() => {
                                if (isFinal) {
                                    return (
                                        <div className="final-round">
                                            <p className="final-round-text">Final round completed!</p>
                                            <button
                                                className="btn btn-end-match"
                                                onClick={endMatch}
                                                disabled={isFetching}
                                            >
                                                {isFetching ? "Ending Match..." : "END MATCH & SEE RESULTS"}

                                            </button>
                                        </div>
                                    );
                                }
                                return (
                                    <div className="next-round">
                                        <p className="next-round-text">Ready for next round?</p>
                                        <button
                                            className="btn btn-next-round"
                                            onClick={startNextRound}
                                            disabled={isFetching}
                                        >
                                            {isFetching ? "Starting Round..." : `START NEXT ROUND (${currentRoundNumber + 1}/${totalRounds})`}
                                        </button>
                                    </div>
                                );
                            })()
                        ) : (
                            isFinal ? (
                                <div className="owner-waiting">
                                    <p>Waiting for the match owner to proceed to end the match.</p>
                                </div>
                            ) : (
                                <div className="owner-waiting">
                                    <p>Waiting for the match owner to proceed to the next round.</p>
                                </div>
                            )
                        )}
                    </div>
                </>
            )}
        </div>
    );
}

