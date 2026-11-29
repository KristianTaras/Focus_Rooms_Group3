package hr.algebra.dto;

import java.util.List;

// Sent to /topic/rooms/{roomId} whenever someone joins or leaves; lists who is online now
public record PresenceMessage(String type, Long roomId, List<ParticipantResponse> participants) {

    public static final String PRESENCE = "PRESENCE";

    public static PresenceMessage of(Long roomId, List<ParticipantResponse> participants) {
        return new PresenceMessage(PRESENCE, roomId, participants);
    }
}
