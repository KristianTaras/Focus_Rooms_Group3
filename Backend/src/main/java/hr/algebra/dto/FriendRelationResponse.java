package hr.algebra.dto;

public record FriendRelationResponse(Long userId, Long otherUserId, FriendRelation relation) {}
