import gmailLogo from "../assets/gmail.svg";
import wikipediaLogo from "../assets/wikipedia.svg";


export function AboutPage() {
        const recipients = [
            "A51476@alunos.isel.pt",
            "A51460@alunos.isel.pt",
            "A53987@alunos.isel.pt"
        ];
        const subject = "Poker Dice";
        const body = "I would like to know more about the Poker Dice app! Let me know!";

        const handleSendEmail = () => {
            globalThis.location.href = `mailto:${recipients.join(',')}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
        };
    return (
        <div className="about-container">
            <h2>Welcome to Poker Dice!</h2>
            <div className="about-card">
                <div>
                    <strong>Crafted by group 5 for the DAW subject at ISEL in 2025/2026</strong>
                </div>
                <div className="about-info">
                    <div className="about-field">
                        Frederico Silva - 51476
                    </div>
                    <div className="about-field">
                        Jorge Albino - 51460
                    </div>
                    <div className="about-field">
                        Arne Vanderstraeten - 53987
                    </div>
                </div>
            </div>
            <div className="about-card">
                <h3> How to play?</h3>
                <div className="about-info">
                    <div className="about-field">
                        The classic poker dice game is played with five six-sided dice and two or more players, but typically no more than five. Each player has a total of three rolls and the ability to hold dice in between rolls. After the three rolls, the best hand wins.
                    </div>
                </div>
            </div>
            <div className="about-logos">
                <a href="https://en.wikipedia.org/wiki/Poker_dice" target="_blank">
                    <img src={wikipediaLogo} className="logo-about" alt="Wikipedia logo" />
                </a>
                <button className="logo-btn" onClick={handleSendEmail}>
                    <img src={gmailLogo} className="logo-about" alt="Gmail logo" />
                </button>
                </div>
        </div>
    );
}