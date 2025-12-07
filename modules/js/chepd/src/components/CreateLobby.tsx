import React, {useReducer} from "react";
import { useNavigate, Link } from "react-router"; // or "react-router-dom"
import {api, ApiError} from "../api";
import "../styles/App.css";

type State = {
    name: string;
    description: string;
    timePerRound: number;
    rounds: number;
    expectedUsers: number;
    error: string | undefined;
    stage: "editing" | "posting" | "succeed" | "failed";
};

type Action =
    | { type: "field-change"; field: keyof State; value: string | number }
    | { type: "post" }
    | { type: "success" }
    | { type: "error"; message: string };

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "field-change":
            return {
                ...state,
                [action.field]: action.value,
            };
        case "post":
            return {
                ...state,
                stage: "posting",
                error: undefined,
            };
        case "success":
            return {
                ...state,
                stage: "succeed",
                error: undefined,
            };
        case "error":
            return {
                ...state,
                stage: "failed",
                error: action.message,
            };
        default:
            return state;
    }
}

const initialState: State = {
    name: "",
    description: "",
    timePerRound: 60,
    rounds: 3,
    expectedUsers: 4,
    error: undefined,
    stage: "editing",
};

export function CreateLobby() {
    const [state, dispatch] = useReducer(reducer, initialState);
    const navigate = useNavigate();

    const loading = state.stage === "posting";

    const handleChange = (
        e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>
    ) => {
        const { name, value, type } = e.target;

        // converts value to number
        const finalValue = type === "number" ? Number(value) : value;

        dispatch({
            type: "field-change",
            field: name as keyof State,
            value: finalValue,
        });
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        dispatch({ type: "post" });

        try{
            const newLobby = await api.createLobby(
                {
                    name: state.name,
                    description: state.description,
                    timePerRound: state.timePerRound,
                    rounds: state.rounds,
                    expectedUsers: state.expectedUsers,
                }
            );
            dispatch({ type: "success" });
            navigate(`/lobbies/${newLobby.id}`);
        } catch (error) {
            if (error instanceof ApiError) {
                dispatch({ type: "error", message: error.message });
            } else {
                dispatch({
                    type: "error",
                    message: "An error occurred during registration",
                });
            }
        }
    };

    return (
        <div className="card-container">
            <div className="card">
                <h2>Create New Lobby</h2>

                {state.error && <div className="lobby-list-error" style={{marginBottom: '1rem'}}>{state.error}</div>}

                <form onSubmit={handleSubmit} style={{ maxWidth: '100%' }}>
                    <div>
                        <label htmlFor="name">Lobby Name</label>
                        <input
                            type="text"
                            id="name"
                            name="name"
                            value={state.name}
                            onChange={handleChange}
                            required
                            placeholder="e.g. Gambling Kings"
                        />
                    </div>

                    <div>
                        <label htmlFor="description">Description</label>
                        <textarea
                            id="description"
                            name="description"
                            value={state.description}
                            onChange={handleChange}
                            rows={3}
                            required
                            placeholder="Describe the match rules, for example..."
                        />
                    </div>

                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '1rem' }}>
                        <div>
                            <label htmlFor="expectedUsers">Max Players</label>
                            <input
                                type="number"
                                id="expectedUsers"
                                name="expectedUsers"
                                value={state.expectedUsers}
                                onChange={handleChange}
                                min={2}
                                max={10}
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="rounds">Rounds</label>
                            <input
                                type="number"
                                id="rounds"
                                name="rounds"
                                value={state.rounds}
                                onChange={handleChange}
                                min={1}
                                max={20}
                                required
                            />
                        </div>

                        <div>
                            <label htmlFor="timePerRound">Time (sec)</label>
                            <input
                                type="number"
                                id="timePerRound"
                                name="timePerRound"
                                value={state.timePerRound}
                                onChange={handleChange}
                                min={10}
                                step={10}
                                required
                            />
                        </div>
                    </div>

                    <div style={{ display: 'flex', gap: '1rem', marginTop: '1rem' }}>
                        <button
                            type="submit"
                            className="primary"
                            disabled={loading}
                            style={{ flex: 1 }}
                        >
                            {loading ? "Creating..." : "Create Lobby"}
                        </button>

                        <Link to="/lobbies" style={{ textDecoration: 'none' }}>
                            <button type="button" disabled={loading}>
                                Cancel
                            </button>
                        </Link>
                    </div>
                </form>
            </div>
        </div>
    );
}