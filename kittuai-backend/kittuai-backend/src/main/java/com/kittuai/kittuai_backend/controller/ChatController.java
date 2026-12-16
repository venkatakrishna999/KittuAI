
package com.kittuai.kittuai_backend.controller;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.kittuai.kittuai_backend.dto.chat.ChatMessageResponse;
import com.kittuai.kittuai_backend.dto.chat.ChatResponse;
import com.kittuai.kittuai_backend.dto.chat.ConversationResponse;
import com.kittuai.kittuai_backend.dto.chat.CreateConversationRequest;
import com.kittuai.kittuai_backend.dto.chat.SendMessageRequest;

import com.kittuai.kittuai_backend.service.ChatService;

import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // ==========================================
    // CREATE CONVERSATION
    // ==========================================

    @PostMapping("/conversations")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse createConversation(
            Authentication authentication,
            @Valid @RequestBody CreateConversationRequest request) {

        return chatService.createConversation(
                authentication.getName(),
                request
        );
    }

    // ==========================================
    // GET ALL CONVERSATIONS
    // ==========================================

    @GetMapping("/conversations")
    public List<ConversationResponse> getAllConversations(
            Authentication authentication) {

        return chatService.getAllConversations(
                authentication.getName()
        );
    }

    // ==========================================
    // GET CONVERSATION MESSAGES
    // ==========================================

    @GetMapping("/conversations/{conversationId}/messages")
    public List<ChatMessageResponse> getMessages(
            Authentication authentication,
            @PathVariable Long conversationId) {

        return chatService.getConversationMessages(
                authentication.getName(),
                conversationId
        );
    }

    // ==========================================
    // SEND MESSAGE - NORMAL RESPONSE
    // ==========================================

    @PostMapping("/conversations/{conversationId}/messages")
    public ChatResponse sendMessage(
            Authentication authentication,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {

        return chatService.sendMessage(
                authentication.getName(),
                conversationId,
                request
        );
    }

    // ==========================================
    // STREAM MESSAGE - REAL-TIME AI RESPONSE
    // ==========================================

    @PostMapping(
            value = "/conversations/{conversationId}/messages/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public SseEmitter streamMessage(
            Authentication authentication,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {

        String email = authentication.getName();

        // Keep the connection open for up to 3 minutes
        SseEmitter emitter = new SseEmitter(180000L);

        CompletableFuture.runAsync(() -> {

            try {

                // Generate and send AI response chunks
                chatService.streamMessage(
                        email,
                        conversationId,
                        request,
                        chunk -> {
                            try {
                                emitter.send(
                                        SseEmitter.event()
                                                .name("token")
                                                .data(chunk)
                                );
                            } catch (IOException exception) {
                                throw new RuntimeException(
                                        "Failed to send streaming response",
                                        exception
                                );
                            }
                        }
                );

                // Notify frontend that generation is complete
                emitter.send(
                        SseEmitter.event()
                                .name("done")
                                .data("DONE")
                );

                emitter.complete();

            } catch (Exception exception) {

                try {
                    emitter.send(
                            SseEmitter.event()
                                    .name("error")
                                    .data("AI response generation failed")
                    );
                } catch (IOException ignored) {
                    // Connection may already be closed
                }

                emitter.completeWithError(exception);
            }

        });

        return emitter;
    }

    // ==========================================
    // DELETE CONVERSATION
    // ==========================================

    @DeleteMapping("/conversations/{conversationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConversation(
            Authentication authentication,
            @PathVariable Long conversationId) {

        chatService.deleteConversation(
                authentication.getName(),
                conversationId
        );
    }
}
