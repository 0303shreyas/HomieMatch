package com.homiematch.service;

import com.homiematch.dto.chat.ChatMessageResponse;
import com.homiematch.dto.chat.ConversationResponse;
import com.homiematch.entity.ChatMessage;
import com.homiematch.entity.Interest;
import com.homiematch.entity.User;
import com.homiematch.enums.InterestStatus;
import com.homiematch.enums.NotificationType;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.exception.UnauthorizedActionException;
import com.homiematch.repository.ChatMessageRepository;
import com.homiematch.repository.InterestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Module 7 - Real-Time Chat. Messages are always persisted to Postgres first
 * (module 12 - no in-memory-only state), then pushed live over WebSocket by
 * the caller (see ChatWebSocketHandler). Chat is reachable only for an
 * ACCEPTED interest, enforced here regardless of transport.
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final InterestRepository interestRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    @Transactional
    public ChatMessageResponse sendMessage(UUID interestId, UUID senderId, String content) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("Message cannot be empty");
        }
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));

        if (interest.getStatus() != InterestStatus.ACCEPTED) {
            throw new UnauthorizedActionException("Chat unlocks once the owner accepts this interest request");
        }

        boolean isTenant = interest.getTenant().getId().equals(senderId);
        boolean isOwner = interest.getOwner().getId().equals(senderId);
        if (!isTenant && !isOwner) {
            throw new UnauthorizedActionException("You are not part of this conversation");
        }

        boolean firstMessage = chatMessageRepository.countByInterestId(interestId) == 0;

        User sender = isTenant ? interest.getTenant() : interest.getOwner();
        User recipient = isTenant ? interest.getOwner() : interest.getTenant();

        ChatMessage message = ChatMessage.builder()
                .interest(interest)
                .sender(sender)
                .content(content.trim())
                .build();
        message = chatMessageRepository.save(message);

        notificationService.notify(recipient, NotificationType.NEW_CHAT_MESSAGE,
                "New message from " + sender.getFullName(),
                truncate(message.getContent(), 120),
                interest.getId());

        if (firstMessage) {
            activityLogService.log(sender, "CHAT_STARTED", "Chat started for interest on \"" + interest.getListing().getTitle() + "\"");
        }

        return toResponse(message);
    }

    public Set<UUID> getParticipantIds(UUID interestId) {
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        return Set.of(interest.getTenant().getId(), interest.getOwner().getId());
    }

    @Transactional
    public List<ChatMessageResponse> getMessages(User user, UUID interestId) {
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        assertParticipant(interest, user.getId());

        List<ChatMessage> messages = chatMessageRepository.findByInterestIdOrderBySentAtAsc(interestId);

        // Mark messages sent by the other participant as read now that this user is viewing them.
        Instant now = Instant.now();
        boolean changed = false;
        for (ChatMessage m : messages) {
            if (!m.getSender().getId().equals(user.getId()) && m.getReadAt() == null) {
                m.setReadAt(now);
                changed = true;
            }
        }
        if (changed) {
            chatMessageRepository.saveAll(messages);
        }

        return messages.stream().map(this::toResponse).toList();
    }

    public List<ConversationResponse> getConversations(User user) {
        List<Interest> asTenant = interestRepository.findByTenantIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(i -> i.getStatus() == InterestStatus.ACCEPTED).toList();
        List<Interest> asOwner = interestRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(i -> i.getStatus() == InterestStatus.ACCEPTED).toList();

        return java.util.stream.Stream.concat(asTenant.stream(), asOwner.stream())
                .map(interest -> {
                    boolean isTenant = interest.getTenant().getId().equals(user.getId());
                    User counterpart = isTenant ? interest.getOwner() : interest.getTenant();
                    ChatMessage last = chatMessageRepository.findFirstByInterestIdOrderBySentAtDesc(interest.getId());
                    long unread = chatMessageRepository.findByInterestIdOrderBySentAtAsc(interest.getId()).stream()
                            .filter(m -> !m.getSender().getId().equals(user.getId()) && m.getReadAt() == null)
                            .count();
                    return new ConversationResponse(
                            interest.getId(), interest.getListing().getId(), interest.getListing().getTitle(),
                            counterpart.getId(), counterpart.getFullName(),
                            last != null ? truncate(last.getContent(), 80) : "No messages yet - say hello!",
                            last != null ? last.getSentAt() : interest.getUpdatedAt(),
                            unread
                    );
                })
                .sorted((a, b) -> b.lastMessageAt().compareTo(a.lastMessageAt()))
                .toList();
    }

    private void assertParticipant(Interest interest, UUID userId) {
        if (!interest.getTenant().getId().equals(userId) && !interest.getOwner().getId().equals(userId)) {
            throw new UnauthorizedActionException("You are not part of this conversation");
        }
    }

    private String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "\u2026";
    }

    private ChatMessageResponse toResponse(ChatMessage m) {
        return new ChatMessageResponse(
                m.getId(), m.getInterest().getId(), m.getSender().getId(), m.getSender().getFullName(),
                m.getContent(), m.getSentAt(), m.getReadAt() != null
        );
    }
}
