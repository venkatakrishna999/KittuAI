import { useEffect, useRef } from "react";
import { Bot, Sparkles } from "lucide-react";

import MessageBubble from "./MessageBubble";
import ChatInput from "./ChatInput";

function ChatWindow({ messages, onSend, loading }) {

    const messagesContainerRef = useRef(null);
    const shouldAutoScrollRef = useRef(true);

    // Detect whether the user is near the bottom.
    const handleScroll = () => {

        const container = messagesContainerRef.current;

        if (!container) return;

        const distanceFromBottom =
            container.scrollHeight -
            container.scrollTop -
            container.clientHeight;

        shouldAutoScrollRef.current = distanceFromBottom < 120;
    };

    // Scroll only when the user has not moved up.
    useEffect(() => {

        const container = messagesContainerRef.current;

        if (!container || !shouldAutoScrollRef.current) {
            return;
        }

        // Instant scrolling avoids repeated smooth-scroll animations
        // while streaming response chunks arrive.
        container.scrollTop = container.scrollHeight;

    }, [messages, loading]);

    return (
        <main className="chat-window">

            {messages.length === 0 ? (

                <div className="welcome-screen">

                    <div className="welcome-icon">
                        <Bot size={45} />
                    </div>

                    <h1>Welcome to KittuAI</h1>

                    <p>
                        Your Personal AI. Your Intelligent World.
                    </p>

                    <div className="suggestion-card">
                        <Sparkles size={20} />

                        <span>
                            Ask me anything. I'm here to help!
                        </span>
                    </div>

                </div>

            ) : (

                <div
                    className="messages-container"
                    ref={messagesContainerRef}
                    onScroll={handleScroll}
                    aria-live="polite"
                    aria-relevant="additions text"
                >

                    {messages.map((message, index) => (

                        <MessageBubble
                            key={message.id ?? `message-${index}`}
                            message={message}
                        />

                    ))}

                    {loading && (
                        <div className="typing-indicator">

                            <Bot size={20} />

                            <span>
                                KittuAI is responding...
                            </span>

                        </div>
                    )}

                </div>

            )}

            <div className="chat-input-wrapper">

                <ChatInput
                    onSend={onSend}
                    loading={loading}
                />

                <p className="disclaimer">
                    KittuAI can make mistakes. Verify important information.
                </p>

            </div>

        </main>
    );
}

export default ChatWindow;