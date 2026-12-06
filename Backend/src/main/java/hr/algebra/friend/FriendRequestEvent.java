package hr.algebra.friend;

import hr.algebra.dto.FriendRequestResponse;

// Published after a friend request changes; recipientId is the user who should be notified
public record FriendRequestEvent(String type, Long recipientId, FriendRequestResponse request) {}
