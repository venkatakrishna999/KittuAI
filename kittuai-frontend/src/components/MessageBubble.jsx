
import { useState } from "react";
import { User, Bot, Copy, Check } from "lucide-react";
import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import rehypeHighlight from "rehype-highlight";

import "highlight.js/styles/github.css";

function MessageBubble({ message }) {
    const isUser = message.role === "USER";
    const [copied, setCopied] = useState(false);

    const copyMessage = async () => {
        try {
            await navigator.clipboard.writeText(message.content || "");

            setCopied(true);

            setTimeout(() => {
                setCopied(false);
            }, 2000);
        } catch (error) {
            console.error("Unable to copy message:", error);
        }
    };

    return (
        <div className={`message-row ${isUser ? "user-row" : "ai-row"}`}>

            {/* Message Avatar */}
            <div className={`message-avatar ${isUser ? "user-avatar" : "ai-avatar"}`}>
                {isUser ? <User size={18} /> : <Bot size={19} />}
            </div>

            {/* Message Content */}
            <div className="message-content">

                <div className="message-sender">
                    {isUser ? "You" : "KittuAI"}
                </div>

                <div
                    className={`message-text ${
                        isUser ? "user-message-text" : "ai-message-text"
                    }`}
                >

                    {/* User Message */}
                    {isUser ? (
                        <div className="plain-message">
                            {message.content}
                        </div>
                    ) : (

                        /* AI Markdown Response */
                        <>
                            <ReactMarkdown
                                remarkPlugins={[remarkGfm]}
                                rehypePlugins={[rehypeHighlight]}
                                components={{
                                    a: ({ children, ...props }) => (
                                        <a
                                            {...props}
                                            target="_blank"
                                            rel="noopener noreferrer"
                                        >
                                            {children}
                                        </a>
                                    ),

                                    code: ({ children, className, ...props }) => {
                                        const isBlock = Boolean(className);

                                        return (
                                            <code
                                                className={
                                                    isBlock
                                                        ? `code-highlight ${className}`
                                                        : "inline-code"
                                                }
                                                {...props}
                                            >
                                                {children}
                                            </code>
                                        );
                                    },

                                    pre: ({ children }) => (
                                        <pre className="code-block">
                                            {children}
                                        </pre>
                                    ),

                                    table: ({ children }) => (
                                        <div className="markdown-table-wrapper">
                                            <table>{children}</table>
                                        </div>
                                    )
                                }}
                            >
                                {message.content || ""}
                            </ReactMarkdown>

                            {/* Streaming Cursor */}
                            {message.streaming && (
                                <span className="streaming-cursor">▍</span>
                            )}
                        </>
                    )}

                </div>

                {/* Copy AI Response */}
                {!isUser && message.content && (
                    <button
                        className="copy-message-button"
                        onClick={copyMessage}
                        title="Copy response"
                        type="button"
                    >
                        {copied ? (
                            <Check size={14} />
                        ) : (
                            <Copy size={14} />
                        )}

                        <span>
                            {copied ? "Copied" : "Copy"}
                        </span>
                    </button>
                )}

            </div>
        </div>
    );
}

export default MessageBubble;
