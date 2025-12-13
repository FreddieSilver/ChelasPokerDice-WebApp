import { NavLink, Outlet, useNavigate, Link } from "react-router";
import { useAuth } from "../AuthContext";
import "../styles/App.css";

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
      <div className="layout-wrapper">
        <header className="navbar">
          <div className="navbar-container">
            <Link to="/" className="navbar-logo">
              Chelas Poker Dice
            </Link>

            <nav className="navbar-links">
              <NavLink
                  to="/lobbies"
                  className={({ isActive }) =>
                      `nav-link ${isActive ? "active" : ""}`
                  }
                  end
              >
                Lobbies
              </NavLink>
                <NavLink
                    to="/about"
                    className={({ isActive }) =>
                        `nav-link ${isActive ? "active" : ""}`
                    }
                    end
                >
                    About
                </NavLink>
                <NavLink
                    to="/invite"
                    className={({ isActive }) =>
                        `nav-link ${isActive ? "active" : ""}`
                    }
                    end
                >
                    Invite Code
                </NavLink>
            </nav>

            <div className="navbar-auth">
              {user ? (
                  <>
                      <Link to="/me" className="navbar-balance-btn" title="Add Funds">
                          <span role="img" aria-label="coin">🔘</span>
                          <span>{user.balance}</span>
                          <div className="balance-plus">
                              +
                          </div>
                      </Link>
                    <NavLink
                        to="/me"
                        className={({ isActive }) =>
                            `nav-link ${isActive ? "active" : ""}`
                        }
                    >
                      {user.name}
                    </NavLink>
                    <button
                        onClick={handleLogout}
                        className="btn-logout"
                    >
                      Logout
                    </button>
                  </>
              ) : (
                  <div className="auth-buttons">
                    <Link to="/login" className="nav-link">
                      Login
                    </Link>
                    <Link to="/register" className="btn-primary-outline">
                      Register
                    </Link>
                  </div>
              )}
            </div>
          </div>
        </header>

        <main className="main-content">
          <Outlet />
        </main>
      </div>
  );
}