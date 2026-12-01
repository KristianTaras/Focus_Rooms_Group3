package hr.algebra.dto;

import hr.algebra.model.Message;

import java.time.Instant;

// Sent to /topic/rooms/{roomId} when someone writes in the room chat
public record ChatMessage(String type, Long id, Long roomId, Long senderId, String senderUsername,
                          String content, Instant sentAt) {

    public static final String CHAT = "CHAT";

    public static ChatMessage from(Message m) {
        return new ChatMessage(CHAT, m.getId(), m.getRoom().getId(), m.getSender().getId(),
                m.getSender().getUsername(), m.getContent(), m.getSentAt());
    }
}
