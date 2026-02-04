package com.yourorg.portfolio.controller;

import com.yourorg.portfolio.dto.ChatRequestDTO;
import com.yourorg.portfolio.dto.ChatResponseDTO;
import com.yourorg.portfolio.service.GeminiChatService;
import com.yourorg.portfolio.util.Constants;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1)
public class ChatController {

    private final GeminiChatService geminiChatService;

    public ChatController(GeminiChatService geminiChatService) {
        this.geminiChatService = geminiChatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponseDTO> chat(@Valid @RequestBody ChatRequestDTO request) {
        return ResponseEntity.ok(geminiChatService.chat(request.getMessage()));
    }
}
