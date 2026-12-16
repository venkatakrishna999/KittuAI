package com.kittuai.kittuai_backend.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(

        @NotBlank(message = "Message content cannot be empty")
        @Size(max = 20000, message = "Message cannot exceed 20000 characters")
        String content

) {
}