package hr.algebra.dto;

// Sent to /topic/users/{userId}/notifications – the same channel as friend and room invitation notifications
public record StudyGroupNotification(String type, StudyGroupInvitationResponse invitation) {
    public static final String RECEIVED = "STUDY_GROUP_INVITATION_RECEIVED";
    public static final String ACCEPTED = "STUDY_GROUP_INVITATION_ACCEPTED";
}
