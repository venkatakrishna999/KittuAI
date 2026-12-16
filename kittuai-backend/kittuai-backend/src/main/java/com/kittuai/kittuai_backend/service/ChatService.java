package com.kittuai.kittuai_backend.service;

import java.util.List;
import java.util.function.Consumer;

import com.kittuai.kittuai_backend.dto.chat.ChatResponse;
import com.kittuai.kittuai_backend.dto.chat.ConversationResponse;
import com.kittuai.kittuai_backend.dto.chat.CreateConversationRequest;
import com.kittuai.kittuai_backend.dto.chat.ChatMessageResponse;
import com.kittuai.kittuai_backend.dto.chat.SendMessageRequest;

public interface ChatService {

    ConversationResponse createConversation(
            String email,
            CreateConversationRequest request
    );

    List<ConversationResponse> getAllConversations(String email);

    List<ChatMessageResponse> getConversationMessages(
            String email,
            Long conversationId
    );

    // Normal message response
    ChatResponse sendMessage(
            String email,
            Long conversationId,
            SendMessageRequest request
    );

    // Streaming message response
    void streamMessage(
            String email,
            Long conversationId,
            SendMessageRequest request,
            Consumer<String> onChunk
    );

    void deleteConversation(
            String email,
            Long conversationId
    );
}