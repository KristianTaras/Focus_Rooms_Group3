package hr.algebra.dto;

import java.time.Instant;

// One chat message in the room transcript
public record TranscriptLine(Long id, Long senderId, String senderUsername, String content, Instant sentAt) {}
