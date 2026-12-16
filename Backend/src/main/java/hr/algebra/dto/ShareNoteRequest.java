package hr.algebra.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ShareNoteRequest(@NotEmpty List<Long> recipientIds, String format) {}
