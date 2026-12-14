package hr.algebra.dto;

import jakarta.validation.constraints.NotNull;

// message is optional
public record SendStudyGroupInvitationRequest(@NotNull Long recipientId, String message) {}
