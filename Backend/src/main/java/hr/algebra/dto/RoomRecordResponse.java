package hr.algebra.dto;

import hr.algebra.model.RoomStatus;

import java.time.Instant;
import java.util.List;

// Room record (G3FR-376): basic data, who took part and the chat transcript
public record RoomRecordResponse(
        Long roomId,
        Instant startTime,
        int durationMinutes,
        Instant endsAt,
        RoomStatus status,
        String subjectName,
        boolean isPrivate,
        String hostUsername,
        List<ParticipantResponse> participants,
        List<TranscriptLine> transcript) {}
