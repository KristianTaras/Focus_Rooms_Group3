package hr.algebra.dto;

import hr.algebra.model.InvitationStatus;
import hr.algebra.model.Room;
import hr.algebra.model.RoomInvitation;
import hr.algebra.model.RoomStatus;

import java.time.Instant;

public record RoomInvitationResponse(
        Long id,
        Long roomId,
        Long hostId,
        String hostUsername,
        Long recipientId,
        String recipientUsername,
        InvitationStatus status,
        Instant startTime,
        int durationMinutes,
        RoomStatus roomStatus,
        Instant createdAt) {

    public static RoomInvitationResponse from(RoomInvitation i) {
        Room room = i.getRoom();
        return new RoomInvitationResponse(i.getId(), room.getId(),
                room.getHost().getId(), room.getHost().getUsername(),
                i.getRecipient().getId(), i.getRecipient().getUsername(),
                i.getStatus(), room.getStartTime(), room.getDurationMinutes(), room.getStatus(),
                i.getCreatedAt());
    }
}
