package hr.algebra.dto;

// Sent to /topic/users/{userId}/notifications
public record FriendNotification(String type, FriendRequestResponse request) {

    public static final String FRIEND_REQUEST_RECEIVED = "FRIEND_REQUEST_RECEIVED";
    public static final String FRIEND_REQUEST_ACCEPTED = "FRIEND_REQUEST_ACCEPTED";
    public static final String FRIEND_REMOVED = "FRIEND_REMOVED";
}
