package hr.algebra.dto;

import hr.algebra.model.InvitationStatus;
import hr.algebra.model.StudyGroupInvitation;

import java.time.Instant;

public record StudyGroupInvitationResponse(
        Long id,
        Long senderId,
        String senderUsername,
        Long recipientId,
        String recipientUsername,
        String message,
        InvitationStatus status,
        Instant createdAt) {

    public static StudyGroupInvitationResponse from(StudyGroupInvitation i) {
        return new StudyGroupInvitationResponse(i.getId(),
                i.getSender().getId(), i.getSender().getUsername(),
                i.getRecipient().getId(), i.getRecipient().getUsername(),
                i.getMessage(), i.getStatus(), i.getCreatedAt());
    }
}
