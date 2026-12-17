
package com.kittuai.kittuai_backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.kittuai.kittuai_backend.ai.AIMessage;
import com.kittuai.kittuai_backend.ai.AIService;

import com.kittuai.kittuai_backend.dto.chat.ChatMessageResponse;
import com.kittuai.kittuai_backend.dto.chat.ChatResponse;
import com.kittuai.kittuai_backend.dto.chat.ConversationResponse;
import com.kittuai.kittuai_backend.dto.chat.CreateConversationRequest;
import com.kittuai.kittuai_backend.dto.chat.SendMessageRequest;

import com.kittuai.kittuai_backend.entity.Conversation;
import com.kittuai.kittuai_backend.entity.Message;
import com.kittuai.kittuai_backend.entity.User;

import com.kittuai.kittuai_backend.enums.AIProvider;
import com.kittuai.kittuai_backend.enums.MessageRole;

import com.kittuai.kittuai_backend.repository.ConversationRepository;
import com.kittuai.kittuai_backend.repository.MessageRepository;
import com.kittuai.kittuai_backend.repository.UserRepository;

import com.kittuai.kittuai_backend.service.ChatService;

@Service
@RequiredArgsConstructor
@Transactional
public class ChatServiceImpl implements ChatService {

    private final ConversationRepository conversationRepository;

    private final MessageRepository messageRepository;

    private final UserRepository userRepository;

    private final AIService aiService;

    // AI provider override from environment configuration
    @Value("${app.ai.provider:}")
    private String configuredProvider;

    // ==========================================
    // GET EFFECTIVE AI PROVIDER
    // ==========================================

    private AIProvider getEffectiveProvider(AIProvider savedProvider) {

        // If no environment provider is configured,
        // use the provider saved in the conversation.
        if (configuredProvider == null || configuredProvider.isBlank()) {
            return savedProvider;
        }

        try {

            return AIProvider.valueOf(
                    configuredProvider.trim().toUpperCase()
            );

        } catch (IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "Invalid AI provider configured: " + configuredProvider
            );
        }
    }

    // ==========================================
    // CREATE CONVERSATION
    // ==========================================

    @Override
    public ConversationResponse createConversation(
            String email,
            CreateConversationRequest request) {

        User user = getUser(email);

        Conversation conversation = new Conversation();

        conversation.setTitle(request.title());

        conversation.setProvider(
                getEffectiveProvider(request.provider())
        );

        conversation.setUser(user);

        Conversation saved = conversationRepository.save(conversation);

        return mapConversation(saved);
    }

    // ==========================================
    // GET ALL CONVERSATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<ConversationResponse> getAllConversations(String email) {

        User user = getUser(email);

        return conversationRepository
                .findByUserIdOrderByUpdatedAtDesc(user.getId())
                .stream()
                .map(this::mapConversation)
                .toList();
    }

    // ==========================================
    // GET CONVERSATION MESSAGES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getConversationMessages(
            String email,
            Long conversationId) {

        User user = getUser(email);

        getOwnedConversation(conversationId, user.getId());

        return messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(this::mapMessage)
                .toList();
    }

    // ==========================================
    // SEND MESSAGE - NORMAL RESPONSE
    // ==========================================

    @Override
    public ChatResponse sendMessage(
            String email,
            Long conversationId,
            SendMessageRequest request) {

        User user = getUser(email);

        Conversation conversation =
                getOwnedConversation(conversationId, user.getId());

        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty");
        }

        // Retrieve previous conversation history
        List<Message> previousMessages =
                messageRepository
                        .findByConversationIdOrderByCreatedAtAsc(conversationId);

        // Keep only the latest 20 messages
        int startIndex = Math.max(0, previousMessages.size() - 20);

        List<AIMessage> history = previousMessages
                .subList(startIndex, previousMessages.size())
                .stream()
                .map(message -> new AIMessage(
                        message.getRole().name().toLowerCase(),
                        message.getContent()
                ))
                .collect(Collectors.toList());

        // Add current user message to history
        history.add(new AIMessage("user", request.content()));

        // Save user message
        Message userMessage = new Message();

        userMessage.setConversation(conversation);
        userMessage.setRole(MessageRole.USER);
        userMessage.setContent(request.content());

        Message savedUserMessage = messageRepository.save(userMessage);

        // Generate AI response using effective provider
        AIProvider provider =
                getEffectiveProvider(conversation.getProvider());

        String aiReply = aiService.generateResponse(
                provider,
                history
        );

        // Save assistant response
        Message assistantMessage = new Message();

        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(MessageRole.ASSISTANT);
        assistantMessage.setContent(aiReply);

        Message savedAssistantMessage =
                messageRepository.save(assistantMessage);

        // Update conversation timestamp
        conversation.setUpdatedAt(LocalDateTime.now());

        conversationRepository.save(conversation);

        return new ChatResponse(
                conversation.getId(),
                mapMessage(savedUserMessage),
                mapMessage(savedAssistantMessage),
                LocalDateTime.now()
        );
    }

    // ==========================================
    // STREAM MESSAGE - REAL-TIME RESPONSE
    // ==========================================

    @Override
    public void streamMessage(
            String email,
            Long conversationId,
            SendMessageRequest request,
            Consumer<String> onChunk) {

        User user = getUser(email);

        Conversation conversation =
                getOwnedConversation(conversationId, user.getId());

        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty");
        }

        // Retrieve previous conversation history
        List<Message> previousMessages =
                messageRepository
                        .findByConversationIdOrderByCreatedAtAsc(conversationId);

        // Keep only the latest 20 messages
        int startIndex = Math.max(0, previousMessages.size() - 20);

        List<AIMessage> history = previousMessages
                .subList(startIndex, previousMessages.size())
                .stream()
                .map(message -> new AIMessage(
                        message.getRole().name().toLowerCase(),
                        message.getContent()
                ))
                .collect(Collectors.toList());

        // Add current user message
        history.add(new AIMessage("user", request.content()));

        // Save user message
        Message userMessage = new Message();

        userMessage.setConversation(conversation);
        userMessage.setRole(MessageRole.USER);
        userMessage.setContent(request.content());

        messageRepository.save(userMessage);

        // Collect the complete AI response while streaming
        StringBuilder fullResponse = new StringBuilder();

        // Select effective provider
        AIProvider provider =
                getEffectiveProvider(conversation.getProvider());

        // Generate streaming response
        aiService.generateStreamingResponse(
                provider,
                history,
                chunk -> {
                    fullResponse.append(chunk);
                    onChunk.accept(chunk);
                }
        );

        // Save complete assistant response
        Message assistantMessage = new Message();

        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(MessageRole.ASSISTANT);
        assistantMessage.setContent(fullResponse.toString());

        messageRepository.save(assistantMessage);

        // Update conversation timestamp
        conversation.setUpdatedAt(LocalDateTime.now());

        conversationRepository.save(conversation);
    }

    // ==========================================
    // DELETE CONVERSATION
    // ==========================================

    @Override
    public void deleteConversation(
            String email,
            Long conversationId) {

        User user = getUser(email);

        getOwnedConversation(conversationId, user.getId());

        messageRepository.deleteByConversationId(conversationId);

        conversationRepository.deleteById(conversationId);
    }

    // ==========================================
    // GET USER
    // ==========================================

    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );
    }

    // ==========================================
    // GET OWNED CONVERSATION
    // ==========================================

    private Conversation getOwnedConversation(
            Long conversationId,
            Long userId) {

        return conversationRepository
                .findByIdAndUserId(conversationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conversation not found")
                );
    }

    // ==========================================
    // MAP CONVERSATION RESPONSE
    // ==========================================

    private ConversationResponse mapConversation(
            Conversation conversation) {

        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                getEffectiveProvider(conversation.getProvider()),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    // ==========================================
    // MAP MESSAGE RESPONSE
    // ==========================================

    private ChatMessageResponse mapMessage(Message message) {

        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
