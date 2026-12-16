package com.kittuai.kittuai_backend.ai;

import java.util.List;
import java.util.function.Consumer;

import com.kittuai.kittuai_backend.enums.AIProvider;

public interface AIService {

    String generateResponse(
            AIProvider provider,
            List<AIMessage> conversationHistory
    );

    void generateStreamingResponse(
            AIProvider provider,
            List<AIMessage> conversationHistory,
            Consumer<String> onChunk
    );
}