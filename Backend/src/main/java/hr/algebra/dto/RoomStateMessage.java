package hr.algebra.dto;

import java.time.Instant;

// Sent to the joining user, so a (re)connected client can resume the room and its timer
public record RoomStateMessage(String type, Long roomId, String status,
                               Instant startTime, Instant endsAt, Instant serverTime) {

    public static final String ROOM_STATE = "ROOM_STATE";
}
