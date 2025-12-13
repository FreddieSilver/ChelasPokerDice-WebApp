import React, {createContext, useContext, useState, useCallback, useEffect, useMemo} from "react";
import type { UserAuth } from "./types";
import { api } from "./api";


interface AuthContextType {
    user: UserAuth | null;
    login: () => Promise<void>;
    logout: () => Promise<void>;
    isLoading: boolean;
    refreshUser: () => Promise<void>; // Added
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
    const [user, setUser] = useState<UserAuth | null>(null);
    // Start as true so we check session immediately on mount
    const [isLoading, setIsLoading] = useState<boolean>(true);

    // Function to check if the cookie is valid by asking the server
    const checkSession = useCallback(async () => {
        try {
            setIsLoading(true);
            const userData = await api.getMe(); // Calls /api/users/me
            setUser(userData);
        } catch (error) {
            // If 401 or network error, we assume logged out
            console.log("No active session found");
            setUser(null);
        } finally {
            setIsLoading(false);
        }
    }, []);

    // Check session on mount (refreshing the page)
    useEffect(() => {
        checkSession();
    }, [checkSession]);

    // LOGIN:
    // The Login component calls API -> API sets Cookie -> We call this to update UI
    const login = async () => {
        await checkSession();
    };

    // LOGOUT:
    // We must tell server to delete cookie, then clear local state
    const logout = async () => {
        try {
            await api.logout();
        } catch (e) {
            console.error("Logout failed", e);
        } finally {
            setUser(null);
            // Optional: Redirect to login is handled by Layout/Router usually
        }
    };

    const contextValue = useMemo(() => ({
        user,
        login,
        logout,
        isLoading,
        refreshUser: checkSession
    }), [user, login, logout, isLoading, checkSession]);

    return (
        <AuthContext.Provider value={contextValue}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
