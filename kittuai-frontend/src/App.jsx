import { useEffect, useState } from "react";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { Preferences } from "@capacitor/preferences";

import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";

import "./App.css";

function ProtectedRoute({ children }) {
    const token = localStorage.getItem("token");

    return token ? children : <Navigate to="/login" replace />;
}

function PublicRoute({ children }) {
    const token = localStorage.getItem("token");

    return token ? <Navigate to="/chat" replace /> : children;
}

function App() {
    const [initialized, setInitialized] = useState(false);

    useEffect(() => {
        const restoreSession = async () => {
            try {
                const { value: savedToken } =
                    await Preferences.get({ key: "token" });

                const { value: savedUser } =
                    await Preferences.get({ key: "user" });

                if (savedToken) {
                    localStorage.setItem("token", savedToken);
                }

                if (savedUser) {
                    localStorage.setItem("user", savedUser);
                }
            } catch (error) {
                console.error("Session restoration failed:", error);
            } finally {
                setInitialized(true);
            }
        };

        restoreSession();
    }, []);

    if (!initialized) {
        return <div>Loading KittuAI...</div>;
    }

    const token = localStorage.getItem("token");

    return (
        <BrowserRouter>
            <Routes>
                <Route
                    path="/"
                    element={
                        <Navigate
                            to={token ? "/chat" : "/register"}
                            replace
                        />
                    }
                />

                <Route
                    path="/login"
                    element={
                        <PublicRoute>
                            <Login />
                        </PublicRoute>
                    }
                />

                <Route
                    path="/register"
                    element={
                        <PublicRoute>
                            <Register />
                        </PublicRoute>
                    }
                />

                <Route
                    path="/chat"
                    element={
                        <ProtectedRoute>
                            <Dashboard />
                        </ProtectedRoute>
                    }
                />

                <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
        </BrowserRouter>
    );
}

export default App;
