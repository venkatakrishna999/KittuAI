
import api from "./api";

export const createConversation = async (data) => {
    const response = await api.post("/chat/conversations", data);
    return response.data;
};

export const getConversations = async () => {
    const response = await api.get("/chat/conversations");
    return response.data;
};

export const getMessages = async (conversationId) => {
    const response = await api.get(
        `/chat/conversations/${conversationId}/messages`
    );
    return response.data;
};

export const sendMessage = async (conversationId, content) => {
    const response = await api.post(
        `/chat/conversations/${conversationId}/messages`,
        { content }
    );
    return response.data;
};

export const deleteConversation = async (conversationId) => {
    const response = await api.delete(
        `/chat/conversations/${conversationId}`
    );
    return response.data;
};

// REAL-TIME STREAMING
export const streamMessage = async (
    conversationId,
    content,
    onChunk,
    onComplete,
    onError
) => {
    try {
        const token = localStorage.getItem("token");

        const response = await fetch(
            `http://localhost:3333/api/chat/conversations/${conversationId}/messages/stream`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "text/event-stream",
                    ...(token && {
                        Authorization: `Bearer ${token}`
                    })
                },
                body: JSON.stringify({ content })
            }
        );

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || `HTTP error: ${response.status}`);
        }

        if (!response.body) {
            throw new Error("Streaming response is not supported.");
        }

        const reader = response.body.getReader();
        const decoder = new TextDecoder("utf-8");

        let buffer = "";
        let completed = false;

        const processEvent = (eventText) => {
            let eventName = "message";
            const dataLines = [];

            for (const line of eventText.split("\n")) {
                if (line.startsWith("event:")) {
                    eventName = line.slice(6).trim();
                } else if (line.startsWith("data:")) {
                    let value = line.slice(5);

                    // Remove only the SSE separator space.
                    // Do NOT trim the actual streamed content.
                    if (value.startsWith(" ")) {
                        value = value.slice(1);
                    }

                    dataLines.push(value);
                }
            }

            const data = dataLines.join("\n");

            if (eventName === "token") {
                onChunk(data);
            } else if (eventName === "done") {
                completed = true;
                onComplete?.();
            } else if (eventName === "error") {
                throw new Error(data || "Streaming failed.");
            }
        };

        while (true) {
            const { value, done } = await reader.read();

            if (done) {
                buffer += decoder.decode();
                break;
            }

            buffer += decoder.decode(value, { stream: true });

            buffer = buffer.replace(/\r\n/g, "\n");

            let boundary;

            while ((boundary = buffer.indexOf("\n\n")) !== -1) {
                const eventText = buffer.slice(0, boundary);
                buffer = buffer.slice(boundary + 2);

                if (eventText.trim()) {
                    processEvent(eventText);
                }
            }
        }

        // Process any remaining event.
        if (buffer.trim()) {
            processEvent(buffer);
        }

        if (!completed) {
            throw new Error("Stream ended before completion.");
        }

    } catch (error) {
        console.error("Streaming error:", error);
        onError?.(error.message || "Network error");
    }
};
