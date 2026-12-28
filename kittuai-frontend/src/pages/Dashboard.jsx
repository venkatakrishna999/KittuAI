
import { useEffect, useState } from "react";
import { logoutUser } from "../services/authService";
import Sidebar from "../components/Sidebar";
import Header from "../components/Header";
import ChatWindow from "../components/ChatWindow";

import {
    createConversation,
    getConversations,
    getMessages,
    streamMessage,
    deleteConversation
} from "../services/chatService";

function Dashboard() {

    const [conversations, setConversations] = useState([]);
    const [activeConversation, setActiveConversation] = useState(null);
    const [messages, setMessages] = useState([]);

    const [provider, setProvider] = useState("OLLAMA");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const [sidebarOpen, setSidebarOpen] = useState(false);

    // ==========================================
    // LOAD CONVERSATIONS
    // ==========================================

    useEffect(() => {
        loadConversations();
    }, []);

    const loadConversations = async () => {

        try {

            const data = await getConversations();

            setConversations(data);

        } catch (error) {

            setError(
                error.response?.data?.message ||
                "Unable to load conversations."
            );

        }
    };

    // ==========================================
    // NEW CHAT
    // ==========================================

    const handleNewChat = () => {

        if (loading) return;

        setActiveConversation(null);
        setMessages([]);
        setError("");
        setSidebarOpen(false);

    };

    // ==========================================
    // SELECT CONVERSATION
    // ==========================================

    const handleSelectConversation = async (id) => {

        if (loading) return;

        try {

            setError("");

            const data = await getMessages(id);

            setMessages(data);
            setActiveConversation(id);

            const selected = conversations.find(
                (conversation) => conversation.id === id
            );

            if (selected) {
                setProvider(selected.provider);
            }

            setSidebarOpen(false);

        } catch (error) {

            setError(
                error.response?.data?.message ||
                "Unable to load chat history."
            );

        }
    };

    // ==========================================
    // SEND MESSAGE WITH REAL-TIME STREAMING
    // ==========================================

    const handleSendMessage = async (content) => {

        if (loading || !content.trim()) return;

        setLoading(true);
        setError("");

        let streamFailed = false;

        try {

            let conversationId = activeConversation;

            // Create conversation if this is the first message
            if (!conversationId) {

                const conversation = await createConversation({
                    title: content.substring(0, 80),
                    provider: provider
                });

                conversationId = conversation.id;

                setActiveConversation(conversationId);

                setConversations((previous) => [
                    conversation,
                    ...previous
                ]);
            }

            // Temporary IDs for displaying messages immediately
            const userMessageId = `user-${Date.now()}`;
            const assistantMessageId = `assistant-${Date.now()}`;

            // Display user message immediately
            setMessages((previous) => [
                ...previous,
                {
                    id: userMessageId,
                    role: "USER",
                    content: content
                },
                {
                    id: assistantMessageId,
                    role: "ASSISTANT",
                    content: ""
                }
            ]);

            // Start streaming response
            await streamMessage(
                conversationId,
                content,

                // Receive each AI text chunk
                (chunk) => {

                    setMessages((previous) =>
                        previous.map((message) => {

                            if (message.id === assistantMessageId) {

                                return {
                                    ...message,
                                    content: message.content + chunk
                                };

                            }

                            return message;

                        })
                    );

                },

                // Streaming completed
                () => {

                    console.log("KittuAI response completed.");

                },

                // Streaming error
                (streamError) => {

                    streamFailed = true;

                    setError(
                        streamError.message ||
                        "AI response generation failed."
                    );

                }
            );

            // Reload saved messages after successful generation
            if (!streamFailed) {

                const updatedMessages = await getMessages(
                    conversationId
                );

                setMessages(updatedMessages);

                await loadConversations();

            }

        } catch (error) {

            setError(
                error.response?.data?.message ||
                error.message ||
                "Unable to send message. Please try again."
            );

        } finally {

            setLoading(false);

        }
    };

    // ==========================================
    // DELETE CONVERSATION
    // ==========================================

    const handleDeleteConversation = async (id) => {

        if (loading) return;

        try {

            await deleteConversation(id);

            setConversations((previous) =>
                previous.filter(
                    (conversation) => conversation.id !== id
                )
            );

            if (activeConversation === id) {
                handleNewChat();
            }

        } catch (error) {

            setError(
                error.response?.data?.message ||
                "Unable to delete conversation."
            );

        }
    };

   // ==========================================
// LOGOUT
// ==========================================

const handleLogout = async () => {
    try {
        await logoutUser();
    } catch (error) {
        console.error("Logout error:", error);
    } finally {
        localStorage.removeItem("token");
        localStorage.removeItem("user");

        window.location.replace("/login");
    }
};

    // ==========================================
    // DASHBOARD UI
    // ==========================================

    return (

        <div className="dashboard">

            {/* Sidebar overlay */}

            <div
                className={
                    sidebarOpen
                        ? "sidebar-overlay show"
                        : "sidebar-overlay"
                }
                onClick={() => setSidebarOpen(false)}
            />

            {/* Sidebar */}

            <div
                className={
                    sidebarOpen
                        ? "sidebar-container open"
                        : "sidebar-container"
                }
            >

                <Sidebar
                    conversations={conversations}
                    activeConversation={activeConversation}
                    onNewChat={handleNewChat}
                    onSelectConversation={handleSelectConversation}
                    onDeleteConversation={handleDeleteConversation}
                    onLogout={handleLogout}
                    onClose={() => setSidebarOpen(false)}
                />

            </div>

            {/* Main content */}

            <div className="main-content">

                <Header
                    provider={provider}
                    setProvider={setProvider}
                    onMenuClick={() => setSidebarOpen(true)}
                />

                {/* Error message */}

                {error && (

                    <div className="error-banner">

                        {error}

                        <button onClick={() => setError("")}>
                            ×
                        </button>

                    </div>

                )}

                {/* Chat window */}

                <ChatWindow
                    messages={messages}
                    onSend={handleSendMessage}
                    loading={loading}
                />

            </div>

        </div>
    );
}

export default Dashboard;
