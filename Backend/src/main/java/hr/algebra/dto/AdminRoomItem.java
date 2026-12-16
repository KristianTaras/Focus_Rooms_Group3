package hr.algebra.dto;

import hr.algebra.model.RoomStatus;

import java.time.Instant;

public record AdminRoomItem(Long roomId, Instant startTime, int durationMinutes, RoomStatus status,
                            String subjectName, String hostUsername, int participantCount) {}
