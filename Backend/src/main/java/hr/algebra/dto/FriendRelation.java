package hr.algebra.dto;

// How the current user is related to another user (used by the "Add friend" button)
public enum FriendRelation {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    FRIENDS
}
