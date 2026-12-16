package com.kittuai.kittuai_backend.dto.chat;

import com.kittuai.kittuai_backend.enums.MessageRole;

import java.time.LocalDateTime;

public record ChatMessageResponse(

        Long id,
        MessageRole role,
        String content,
        LocalDateTime createdAt

) {
}