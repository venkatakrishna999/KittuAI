package com.kittuai.kittuai_backend.dto.chat;

import com.kittuai.kittuai_backend.enums.AIProvider;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateConversationRequest(

        @NotBlank(message = "Conversation title is required")
        @Size(max = 100, message = "Title cannot exceed 100 characters")
        String title,

        @NotNull(message = "AI provider is required")
        AIProvider provider

) {
}