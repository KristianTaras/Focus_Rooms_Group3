package hr.algebra.dto;

import java.util.List;

// Sent only to the user who asked for it, with all earlier messages of the room (oldest first)
public record ChatHistoryMessage(String type, Long roomId, List<ChatMessage> messages) {

    public static final String CHAT_HISTORY = "CHAT_HISTORY";

    public static ChatHistoryMessage of(Long roomId, List<ChatMessage> messages) {
        return new ChatHistoryMessage(CHAT_HISTORY, roomId, messages);
    }
}
