package com.homiematch.controller;

import com.homiematch.dto.chat.ChatMessageResponse;
import com.homiematch.dto.chat.ConversationResponse;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.ChatService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for conversation list & history. Live delivery happens over
 * the /ws/chat WebSocket endpoint (see WebSocketConfig / ChatWebSocketHandler).
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Conversation list and persisted message history (module 7)")
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationResponse>> conversations(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(chatService.getConversations(principal.getUser()));
    }

    @GetMapping("/conversations/{interestId}/messages")
    public ResponseEntity<List<ChatMessageResponse>> messages(
            @AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID interestId) {
        return ResponseEntity.ok(chatService.getMessages(principal.getUser(), interestId));
    }
}
