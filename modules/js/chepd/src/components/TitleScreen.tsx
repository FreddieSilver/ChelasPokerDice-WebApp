import { Link } from "react-router";
import { useAuth } from "../AuthContext";
import "../styles/App.css";

export default function TitleScreen() {
    const { user } = useAuth();

    return (
        <div className="lobby-list-container">
            <div className="hero-section">
                <h1 className="hero-title">Chelas Poker Dice</h1>
                <p className="hero-subtitle">
                    Crafted by group 26 for the DAW subject at ISEL in 2025/2026
                </p>

                <div className="hero-actions">
                    {user ? (
                        <>
                            <Link to="/lobbies" className="btn-hero" style={{ backgroundColor: "var(--color-primary)", color: "white" }}>
                                Browse Lobbies
                            </Link>
                            <Link to="/lobbies/create" className="btn-hero" style={{ border: "2px solid var(--color-primary)", color: "var(--color-primary)" }}>
                                Create Game
                            </Link>
                        </>
                    ) : (
                        <>
                            <Link to="/login" className="btn-hero" style={{ backgroundColor: "var(--color-primary)", color: "white" }}>
                                Login to Play
                            </Link>
                            <Link to="/register" className="btn-hero" style={{ border: "2px solid var(--color-border)", color: "var(--color-text)" }}>
                                Create Account
                            </Link>
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}