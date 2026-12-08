package hr.algebra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;

import java.time.Instant;

public record RoomResponse(long id, Instant startTime, int durationMinutes, long hostId, RoomStatus status,
                           Long subjectId, String subjectName, @JsonProperty("isPrivate") boolean isPrivate) {

    public static RoomResponse from(Room r) {
        return new RoomResponse(r.getId(), r.getStartTime(), r.getDurationMinutes(), r.getHost().getId(),
                r.getStatus(),
                r.getSubject() == null ? null : r.getSubject().getId(),
                r.getSubject() == null ? null : r.getSubject().getName(),
                r.isPrivate());
    }
}
