import {
    Plus,
    MessageSquare,
    Trash2,
    LogOut,
    Bot,
    PanelLeftClose
} from "lucide-react";

function Sidebar({
    conversations,
    activeConversation,
    onNewChat,
    onSelectConversation,
    onDeleteConversation,
    onLogout,
    onClose
}) {

    return (
        <aside className="sidebar">

            <div className="sidebar-header">

                <div className="brand">
                    <Bot size={30} />
                    <span>KittuAI</span>
                </div>

                <button
                    className="icon-button"
                    title="Close sidebar"
                    onClick={onClose}
                >
                    <PanelLeftClose size={20} />
                </button>

            </div>

            <button
                className="new-chat-button"
                onClick={onNewChat}
            >
                <Plus size={19} />
                <span>New Chat</span>
            </button>

            <div className="history-section">

                <p className="history-title">
                    YOUR CONVERSATIONS
                </p>

                {conversations.map((conversation) => (

                    <div
                        key={conversation.id}
                        className={`history-item ${
                            activeConversation === conversation.id
                                ? "active"
                                : ""
                        }`}
                    >

                        <button
                            className="history-select"
                            onClick={() =>
                                onSelectConversation(conversation.id)
                            }
                        >
                            <MessageSquare size={17} />

                            <span>{conversation.title}</span>
                        </button>

                        <button
                            className="delete-button"
                            onClick={() =>
                                onDeleteConversation(conversation.id)
                            }
                            title="Delete conversation"
                        >
                            <Trash2 size={16} />
                        </button>

                    </div>

                ))}

                {conversations.length === 0 && (
                    <p className="empty-history">
                        Your conversations will appear here.
                    </p>
                )}

            </div>

            <div className="sidebar-footer">

                <button onClick={onLogout}>
                    <LogOut size={18} />
                    <span>Logout</span>
                </button>

            </div>

        </aside>
    );
}

export default Sidebar;
