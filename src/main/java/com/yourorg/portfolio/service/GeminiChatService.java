package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.ChatResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Proxies user messages to Google Gemini API for investment/stock-related chat.
 * API key via application.yml: app.gemini.api-key
 */
@Service
public class GeminiChatService {

    private static final Logger log = LoggerFactory.getLogger(GeminiChatService.class);
    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent";
    private static final String SYSTEM_HINT = "You are a helpful investment assistant. Answer questions about stocks, markets, portfolio concepts, and general investing in a clear, concise way. Do not give specific financial advice or recommendations.";

    private final RestTemplate restTemplate;
    private final String apiKey;

    public GeminiChatService(RestTemplateBuilder builder,
                             @Value("${app.gemini.api-key:}") String apiKey) {
        this.restTemplate = builder.build();
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    public ChatResponseDTO chat(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return new ChatResponseDTO("Please ask a question about stocks or investing.");
        }
        if (apiKey.isEmpty()) {
            log.warn("Gemini API key not configured");
            return new ChatResponseDTO("Chat is not configured. Please set app.gemini.api-key in configuration.");
        }
        try {
            Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                    Map.of(
                        "parts", List.of(Map.of("text", SYSTEM_HINT + "\n\nUser: " + userMessage))
                    )
                ),
                "generationConfig", Map.of(
                    "maxOutputTokens", 1024,
                    "temperature", 0.7
                )
            );
            String url = GEMINI_URL + "?key=" + apiKey;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
            String text = extractReply(resp.getBody());
            return new ChatResponseDTO(text != null ? text : "I couldn't generate a response. Please try again.");
        } catch (Exception e) {
            log.warn("Gemini API call failed: {}", e.getMessage());
            return new ChatResponseDTO("Sorry, the assistant is temporarily unavailable. Please try again later.");
        }
    }

    @SuppressWarnings("unchecked")
    private static String extractReply(Map<String, Object> body) {
        if (body == null) return null;
        Object candidates = body.get("candidates");
        if (!(candidates instanceof List) || ((List<?>) candidates).isEmpty()) return null;
        Object first = ((List<?>) candidates).get(0);
        if (!(first instanceof Map)) return null;
        Object content = ((Map<String, Object>) first).get("content");
        if (!(content instanceof Map)) return null;
        Object parts = ((Map<String, Object>) content).get("parts");
        if (!(parts instanceof List) || ((List<?>) parts).isEmpty()) return null;
        Object part = ((List<?>) parts).get(0);
        if (!(part instanceof Map)) return null;
        return (String) ((Map<String, Object>) part).get("text");
    }
}
