package hr.algebra.dto;

import java.time.Instant;

public record SharedNoteResponse(Long roomId, String subjectName, String sharedByUsername,
                                 String format, Instant sharedAt) {}
