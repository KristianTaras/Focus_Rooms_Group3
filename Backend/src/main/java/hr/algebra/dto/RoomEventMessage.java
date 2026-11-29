package hr.algebra.dto;

import java.time.Instant;

// Sent to /topic/rooms/{roomId}; type ROOM_CLOSED tells clients to leave the room
public record RoomEventMessage(String type, Long roomId, Instant at) {

    public static final String ROOM_CLOSED = "ROOM_CLOSED";

    public static RoomEventMessage closed(Long roomId, Instant at) {
        return new RoomEventMessage(ROOM_CLOSED, roomId, at);
    }
}
