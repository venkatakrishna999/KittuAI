import { Bot, ChevronDown, Menu } from "lucide-react";

function Header({ provider, setProvider, onMenuClick }) {

    return (

        <header className="chat-header">

            <button
                className="mobile-menu-button"
                onClick={onMenuClick}
            >
                <Menu size={22} />
            </button>

            <div className="header-brand">
                <Bot size={24} />
                <span>KittuAI</span>
            </div>

            <div className="provider-selector">

                <select
                    value={provider}
                    onChange={(event) =>
                        setProvider(event.target.value)
                    }
                >
                    <option value="OLLAMA">Ollama - Local AI</option>
                    <option value="GEMINI">Gemini - Cloud AI</option>
                </select>

                <ChevronDown size={16} />

            </div>

        </header>
    );
}

export default Header;