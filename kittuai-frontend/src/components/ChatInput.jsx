
import { useState, useRef } from "react";
import { Send } from "lucide-react";

function ChatInput({ onSend, loading }) {

    const [message, setMessage] = useState("");

    const textareaRef = useRef(null);

    // Send message
    const sendMessage = () => {

        const trimmedMessage = message.trim();

        if (!trimmedMessage || loading) {
            return;
        }

        onSend(trimmedMessage);

        setMessage("");

        if (textareaRef.current) {
            textareaRef.current.style.height = "auto";
        }
    };

    // Form submission
    const handleSubmit = (event) => {

        event.preventDefault();

        sendMessage();
    };

    // Enter = Send
    // Shift + Enter = New line
    const handleKeyDown = (event) => {

        if (event.key === "Enter" && !event.shiftKey) {

            event.preventDefault();

            sendMessage();
        }
    };

    // Handle textarea changes and auto-resize
    const handleChange = (event) => {

        setMessage(event.target.value);

        const textarea = event.target;

        textarea.style.height = "auto";

        textarea.style.height =
            `${Math.min(textarea.scrollHeight, 180)}px`;
    };

    return (

        <form
            className="chat-input-container"
            onSubmit={handleSubmit}
        >

            <textarea
                ref={textareaRef}
                placeholder="Message KittuAI..."
                value={message}
                onChange={handleChange}
                onKeyDown={handleKeyDown}
                rows={1}
                disabled={loading}
            />

            <button
                type="submit"
                disabled={!message.trim() || loading}
                aria-label="Send message"
                title="Send message"
            >
                <Send size={19} />
            </button>

        </form>
    );
}

export default ChatInput;
