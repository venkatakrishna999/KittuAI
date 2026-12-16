package com.kittuai.kittuai_backend.ai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.kittuai.kittuai_backend.enums.AIProvider;
import com.kittuai.kittuai_backend.exception.AIProviderException;

@Service
public class DefaultAIService implements AIService {

    private final RestClient restClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.ai.gemini.model}")
    private String geminiModel;

    @Value("${app.ai.gemini.url}")
    private String geminiUrl;

    @Value("${app.ai.ollama.url}")
    private String ollamaUrl;

    @Value("${app.ai.ollama.model}")
    private String ollamaModel;

    public DefaultAIService() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(90));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    // ==========================================
    // NORMAL AI RESPONSE
    // ==========================================

    @Override
    public String generateResponse(
            AIProvider provider,
            List<AIMessage> conversationHistory) {

        validateRequest(provider, conversationHistory);

        return switch (provider) {

            case GEMINI ->
                    generateGeminiResponse(conversationHistory);

            case OLLAMA ->
                    generateOllamaResponse(conversationHistory);
        };
    }

    // ==========================================
    // STREAMING AI RESPONSE
    // ==========================================

    @Override
    public void generateStreamingResponse(
            AIProvider provider,
            List<AIMessage> conversationHistory,
            Consumer<String> onChunk) {

        validateRequest(provider, conversationHistory);

        if (onChunk == null) {
            throw new IllegalArgumentException(
                    "Chunk consumer is required"
            );
        }

        switch (provider) {

            case OLLAMA ->
                    generateOllamaStreamingResponse(
                            conversationHistory,
                            onChunk
                    );

            case GEMINI -> {

                // Gemini currently uses the existing
                // non-streaming implementation.

                String answer =
                        generateGeminiResponse(conversationHistory);

                if (answer != null && !answer.isEmpty()) {
                    onChunk.accept(answer);
                }
            }
        }
    }

    // ==========================================
    // VALIDATE REQUEST
    // ==========================================

    private void validateRequest(
            AIProvider provider,
            List<AIMessage> conversationHistory) {

        if (provider == null) {
            throw new IllegalArgumentException(
                    "AI provider is required"
            );
        }

        if (conversationHistory == null ||
                conversationHistory.isEmpty()) {

            throw new IllegalArgumentException(
                    "Conversation history cannot be empty"
            );
        }
    }

    // ==========================================
    // GEMINI INTEGRATION
    // ==========================================

    private String generateGeminiResponse(
            List<AIMessage> history) {

        if (geminiApiKey == null ||
                geminiApiKey.isBlank()) {

            throw new AIProviderException(
                    "Gemini API key is not configured"
            );
        }

        try {

            List<Map<String, Object>> contents =
                    new ArrayList<>();

            for (AIMessage message : history) {

                if (message.content() == null ||
                        message.content().isBlank()) {
                    continue;
                }

                // Gemini does not accept system messages
                if ("system".equalsIgnoreCase(message.role())) {
                    continue;
                }

                String role =
                        "assistant".equalsIgnoreCase(message.role())
                                ? "model"
                                : "user";

                // Merge consecutive messages from the same role
                if (!contents.isEmpty()) {

                    Map<String, Object> previous =
                            contents.get(contents.size() - 1);

                    if (role.equals(previous.get("role"))) {

                        @SuppressWarnings("unchecked")
                        List<Map<String, String>> parts =
                                (List<Map<String, String>>)
                                        previous.get("parts");

                        parts.add(
                                Map.of("text", message.content())
                        );

                        continue;
                    }
                }

                Map<String, Object> content =
                        new HashMap<>();

                content.put("role", role);

                content.put(
                        "parts",
                        new ArrayList<>(
                                List.of(
                                        Map.of(
                                                "text",
                                                message.content()
                                        )
                                )
                        )
                );

                contents.add(content);
            }

            if (contents.isEmpty()) {
                throw new AIProviderException(
                        "No valid messages available for Gemini"
                );
            }

            // Gemini expects the conversation to start with user
            while (!contents.isEmpty() &&
                    !"user".equals(contents.get(0).get("role"))) {

                contents.remove(0);
            }

            if (contents.isEmpty()) {
                throw new AIProviderException(
                        "Gemini requires a user message"
                );
            }

            Map<String, Object> requestBody =
                    Map.of("contents", contents);

            JsonNode response = restClient.post()
                    .uri(
                            geminiUrl +
                            "/models/" +
                            geminiModel +
                            ":generateContent"
                    )
                    .header(
                            "x-goog-api-key",
                            geminiApiKey
                    )
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null ||
                    !response.has("candidates") ||
                    response.path("candidates").isEmpty()) {

                throw new AIProviderException(
                        "Gemini returned an empty response"
                );
            }

            String answer = response
                    .path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

            if (answer == null || answer.isBlank()) {

                throw new AIProviderException(
                        "Gemini returned empty text"
                );
            }

            return answer;

        } catch (RestClientResponseException exception) {

            throw new AIProviderException(
                    "Gemini API returned HTTP " +
                    exception.getStatusCode().value() +
                    ": " +
                    exception.getResponseBodyAsString(),
                    exception
            );

        } catch (RestClientException exception) {

            throw new AIProviderException(
                    "Cannot connect to Gemini API. Check your internet connection.",
                    exception
            );
        }
    }

    // ==========================================
    // OLLAMA NORMAL RESPONSE
    // ==========================================

    private String generateOllamaResponse(
            List<AIMessage> history) {

        try {

            List<Map<String, String>> messages =
                    buildOllamaMessages(history);

            Map<String, Object> requestBody =
                    Map.of(
                            "model", ollamaModel,
                            "messages", messages,
                            "stream", false,
                            "keep_alive", "10m"
                    );

            JsonNode response = restClient.post()
                    .uri(ollamaUrl + "/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null ||
                    !response.has("message")) {

                throw new AIProviderException(
                        "Ollama returned an empty response"
                );
            }

            String answer = response
                    .path("message")
                    .path("content")
                    .asText();

            if (answer == null || answer.isBlank()) {

                throw new AIProviderException(
                        "Ollama returned empty text"
                );
            }

            return answer;

        } catch (RestClientResponseException exception) {

            throw new AIProviderException(
                    "Ollama returned HTTP " +
                    exception.getStatusCode().value() +
                    ": " +
                    exception.getResponseBodyAsString(),
                    exception
            );

        } catch (RestClientException exception) {

            throw new AIProviderException(
                    "Cannot connect to Ollama. Make sure Ollama is running.",
                    exception
            );
        }
    }

    // ==========================================
    // OLLAMA STREAMING RESPONSE
    // ==========================================

    private void generateOllamaStreamingResponse(
            List<AIMessage> history,
            Consumer<String> onChunk) {

        try {

            List<Map<String, String>> messages =
                    buildOllamaMessages(history);

            Map<String, Object> requestBody =
                    Map.of(
                            "model", ollamaModel,
                            "messages", messages,
                            "stream", true,
                            "keep_alive", "10m"
                    );

            restClient.post()
                    .uri(ollamaUrl + "/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .exchange((request, response) -> {

                        if (!response.getStatusCode().is2xxSuccessful()) {

                            throw new AIProviderException(
                                    "Ollama returned HTTP " +
                                    response.getStatusCode().value()
                            );
                        }

                        try (BufferedReader reader =
                                     new BufferedReader(
                                             new InputStreamReader(
                                                     response.getBody(),
                                                     StandardCharsets.UTF_8
                                             )
                                     )) {

                            String line;

                            while ((line = reader.readLine()) != null) {

                                if (line.isBlank()) {
                                    continue;
                                }

                                JsonNode json =
                                        objectMapper.readTree(line);

                                String content = json
                                        .path("message")
                                        .path("content")
                                        .asText();

                                if (!content.isEmpty()) {
                                    onChunk.accept(content);
                                }

                                // Ollama indicates completion
                                if (json.path("done").asBoolean()) {
                                    break;
                                }
                            }

                        } catch (IOException exception) {

                            throw new AIProviderException(
                                    "Error reading Ollama streaming response.",
                                    exception
                            );
                        }

                        return null;
                    });

        } catch (RestClientResponseException exception) {

            throw new AIProviderException(
                    "Ollama returned HTTP " +
                    exception.getStatusCode().value() +
                    ": " +
                    exception.getResponseBodyAsString(),
                    exception
            );

        } catch (RestClientException exception) {

            throw new AIProviderException(
                    "Cannot connect to Ollama. Make sure Ollama is running.",
                    exception
            );
        }
    }

    // ==========================================
    // BUILD OLLAMA MESSAGES
    // ==========================================

    private List<Map<String, String>> buildOllamaMessages(
            List<AIMessage> history) {

        List<Map<String, String>> messages =
                new ArrayList<>();

        for (AIMessage message : history) {

            if (message.content() == null ||
                    message.content().isBlank()) {
                continue;
            }

            String role = message.role().toLowerCase();

            if (!List.of(
                    "system",
                    "user",
                    "assistant"
            ).contains(role)) {
                continue;
            }

            messages.add(
                    Map.of(
                            "role", role,
                            "content", message.content()
                    )
            );
        }

        if (messages.isEmpty()) {

            throw new AIProviderException(
                    "No valid messages available for Ollama"
            );
        }

        return messages;
    }
}