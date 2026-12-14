package hr.algebra.dto;

import java.time.Instant;

// One room in the history list (G3FR-376)
public record RoomHistoryItem(
        Long roomId,
        Instant startTime,
        int durationMinutes,
        Long subjectId,
        String subjectName,
        boolean isPrivate,
        String hostUsername,
        int participantCount,
        long messageCount) {}
