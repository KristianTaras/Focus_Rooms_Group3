package hr.algebra.dto;

// Sent to /topic/users/{userId}/notifications (the same channel as friend notifications)
public record InvitationNotification(String type, RoomInvitationResponse invitation) {
    public static final String ROOM_INVITATION_RECEIVED = "ROOM_INVITATION_RECEIVED";
}
