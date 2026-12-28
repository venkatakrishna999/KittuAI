import { Download as DownloadIcon, Bot, ShieldCheck, MessageSquare } from "lucide-react";
import "./Download.css";

function Download() {
    const apkUrl = "https://github.com/venkatakrishna999/KittuAI/releases/download/v1.0.1/app-release.apk";

    return (
        <div className="download-page">
            <nav className="download-navbar">
                <div className="download-brand">
                    <Bot size={30} />
                    <span>KittuAI</span>
                </div>
                <a href="/login" className="download-login">Login</a>
            </nav>

            <main className="download-hero">
                <div className="download-icon">
                    <Bot size={65} />
                </div>

                <h1>Meet KittuAI</h1>

                <h2>Your AI Assistant, Anywhere.</h2>

                <p>
                    Experience intelligent conversations, AI assistance
                    and a smarter way to get things done.
                </p>

                <a href={apkUrl} className="download-button">
                    <DownloadIcon size={22} />
                    Download for Android
                </a>

                <span className="download-version">
                    Version 1.0.1 · Android · Free
                </span>

                <div className="download-features">
                    <div>
                        <MessageSquare size={27} />
                        <h3>Smart Chat</h3>
                        <p>Chat with your AI assistant.</p>
                    </div>

                    <div>
                        <ShieldCheck size={27} />
                        <h3>Easy Access</h3>
                        <p>Access your conversations.</p>
                    </div>

                    <div>
                        <Bot size={27} />
                        <h3>AI Powered</h3>
                        <p>Get help whenever you need it.</p>
                    </div>
                </div>
            </main>

            <footer className="download-footer">
                © 2026 KittuAI. All rights reserved.
            </footer>
        </div>
    );
}

export default Download;