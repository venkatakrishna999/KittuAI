import axios from "axios";
import { Preferences } from "@capacitor/preferences";

const api = axios.create({
    baseURL: "https://kittuai-5ftk.onrender.com/api",
    headers: {
        "Content-Type": "application/json"
    }
});

api.interceptors.request.use(
    async (config) => {
        let token = localStorage.getItem("token");

        if (!token) {
            const result = await Preferences.get({
                key: "token"
            });

            token = result.value;

            if (token) {
                localStorage.setItem("token", token);
            }
        }

        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }

        return config;
    },
    (error) => Promise.reject(error)
);

export default api;
