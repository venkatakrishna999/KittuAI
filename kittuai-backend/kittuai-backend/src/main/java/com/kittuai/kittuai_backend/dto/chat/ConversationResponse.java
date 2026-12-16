package com.kittuai.kittuai_backend.dto.chat;

import com.kittuai.kittuai_backend.enums.AIProvider;

import java.time.LocalDateTime;

public record ConversationResponse(

        Long id,
        String title,
        AIProvider provider,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}