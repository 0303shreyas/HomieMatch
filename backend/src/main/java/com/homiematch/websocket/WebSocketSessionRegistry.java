package com.homiematch.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/** Tracks live WebSocket sessions per user so chat messages can be pushed to whoever is online. */
@Component
public class WebSocketSessionRegistry {

    private final ConcurrentHashMap<UUID, Set<WebSocketSession>> sessionsByUser = new ConcurrentHashMap<>();

    public void register(UUID userId, WebSocketSession session) {
        sessionsByUser.computeIfAbsent(userId, id -> new CopyOnWriteArraySet<>()).add(session);
    }

    public void unregister(UUID userId, WebSocketSession session) {
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                sessionsByUser.remove(userId);
            }
        }
    }

    public Set<WebSocketSession> getSessions(UUID userId) {
        return sessionsByUser.getOrDefault(userId, Collections.emptySet());
    }

    public boolean isOnline(UUID userId) {
        return sessionsByUser.containsKey(userId) && !sessionsByUser.get(userId).isEmpty();
    }
}
