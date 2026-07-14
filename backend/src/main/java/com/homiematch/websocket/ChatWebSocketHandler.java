package com.homiematch.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homiematch.dto.chat.ChatMessageResponse;
import com.homiematch.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Raw WebSocket endpoint (no STOMP/SockJS) so the browser can talk to it with
 * the native WebSocket API. Wire format is small JSON envelopes:
 *   client -> server: {"interestId": "...", "content": "..."}
 *   server -> client: {"type": "message", ...ChatMessageResponse}
 *                     {"type": "error", "message": "..."}
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final WebSocketSessionRegistry sessionRegistry;
    private final ChatService chatService;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) {
        UUID userId = userId(session);
        sessionRegistry.register(userId, session);
        log.debug("WebSocket connected for user {}", userId);
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) throws Exception {
        UUID senderId = userId(session);
        try {
            IncomingChatMessage payload = objectMapper.readValue(message.getPayload(), IncomingChatMessage.class);
            ChatMessageResponse saved = chatService.sendMessage(payload.interestId(), senderId, payload.content());

            String outgoing = objectMapper.writeValueAsString(new OutgoingEnvelope("message", saved));

            Set<UUID> participants = chatService.getParticipantIds(payload.interestId());
            for (UUID participantId : participants) {
                for (WebSocketSession s : sessionRegistry.getSessions(participantId)) {
                    if (s.isOpen()) {
                        s.sendMessage(new TextMessage(outgoing));
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to process chat message from {}: {}", senderId, ex.getMessage());
            String errorPayload = objectMapper.writeValueAsString(Map.of(
                    "type", "error",
                    "message", ex.getMessage() != null ? ex.getMessage() : "Could not send message"
            ));
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(errorPayload));
            }
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        sessionRegistry.unregister(userId(session), session);
    }

    private UUID userId(WebSocketSession session) {
        return (UUID) session.getAttributes().get("userId");
    }

    private record IncomingChatMessage(UUID interestId, String content) {}
    private record OutgoingEnvelope(String type, ChatMessageResponse message) {}
}
