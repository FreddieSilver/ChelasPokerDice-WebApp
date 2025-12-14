import "./styles/App.css";
import { createRoot } from "react-dom/client";
import { createBrowserRouter, RouterProvider } from "react-router";
import { AuthProvider } from "./AuthContext";
import { Layout } from "./components/Layout";
import { Login } from "./components/Login";
import { Register } from "./components/Register";
import { UserProfile } from "./components/UserProfile";
import LobbyList from "./components/LobbyList";
import Lobby from  "./components/Lobby";
import TitleScreen from "./components/TitleScreen.tsx";
import { AboutPage } from "./components/AboutPage";
import { ProtectedRoute } from "./components/ProtectedRoute";
import {CreateLobby} from "./components/CreateLobby.tsx";
import {GameScreen} from "./components/GameScreen.tsx";
import { InvitePage } from "./components/InvitePage";
import { MatchResultPage }from "./components/MatchResultPage.tsx";


const router = createBrowserRouter([
    {
        path: "/",
        element: <Layout />,
        children: [
            {
                path: "",
                element: <TitleScreen/>
            },
            {
                path: "lobbies",
                element:
                  <LobbyList />
            },
          {
            path: "/lobbies/create",
            element: (
                <ProtectedRoute>
                    <CreateLobby/>
                </ProtectedRoute>
            )
          },
          {
            path: "/lobbies/:id",
              element: (
                  <ProtectedRoute>
                      <Lobby />
                  </ProtectedRoute>
              )

          },
          {
              path: "matches/:id",
              element: (
                  <ProtectedRoute>
                      <GameScreen />
                  </ProtectedRoute>
              )
          },
          {
              path: "matches/:id/result",
              element: (
                  <ProtectedRoute>
                      <MatchResultPage />
                  </ProtectedRoute>
              )
          },
          {
            path: "login",
            element: <Login />,
          },
          {
            path: "register",
            element: <Register />,
          },
          {
            path: "me",
            element: (
              <ProtectedRoute>
                <UserProfile />
              </ProtectedRoute>
            ),
          },
            {
             path: "about",
             element: (
                 <AboutPage/>
             )
            },
            {
              path: "invite",
              element: (
                <ProtectedRoute>
                  <InvitePage />
                </ProtectedRoute>
              ),
            }
        ],
    },
]);

const container =
    document.getElementById("root") ??
    (() => {
      const el = document.createElement("div");
      el.id = "root";
      document.body.appendChild(el);
      return el;
    })();

createRoot(container).render(
  <AuthProvider>
    <RouterProvider router={router} />
  </AuthProvider>
);
