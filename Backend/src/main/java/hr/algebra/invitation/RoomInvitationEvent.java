package hr.algebra.invitation;

import hr.algebra.dto.RoomInvitationResponse;

// Published when an invitation is created; the recipient is notified after the room is saved
public record RoomInvitationEvent(Long recipientId, RoomInvitationResponse invitation) {}
