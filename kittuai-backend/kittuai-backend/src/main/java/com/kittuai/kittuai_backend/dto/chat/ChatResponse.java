package com.kittuai.kittuai_backend.dto.chat;

import java.time.LocalDateTime;

public record ChatResponse(

        Long conversationId,
        ChatMessageResponse userMessage,
        ChatMessageResponse assistantMessage,
        LocalDateTime responseTime

) {
}