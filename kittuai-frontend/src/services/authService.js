import api from "./api";
import { Preferences } from "@capacitor/preferences";

export const registerUser = async (userData) => {
    const response = await api.post("/auth/register", userData);
    return response.data;
};

export const loginUser = async (credentials) => {
    const response = await api.post("/auth/login", credentials);

    const data = response.data;

    // Save token in Android native storage
    await Preferences.set({
        key: "token",
        value: data.token
    });

    // Keep localStorage for existing frontend code
    localStorage.setItem("token", data.token);

    const user = {
        userId: data.userId,
        fullName: data.fullName,
        email: data.email,
        role: data.role
    };

    await Preferences.set({
        key: "user",
        value: JSON.stringify(user)
    });

    localStorage.setItem("user", JSON.stringify(user));

    return data;
};

export const logoutUser = async () => {
    await Preferences.remove({ key: "token" });
    await Preferences.remove({ key: "user" });

    localStorage.removeItem("token");
    localStorage.removeItem("user");
};
