package hr.algebra.dto;

import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;

import java.time.Instant;

public record FriendRequestResponse(Long id, Long requesterId, String requesterUsername,
                                    Long addresseeId, String addresseeUsername,
                                    FriendshipStatus status, Instant createdAt) {

    public static FriendRequestResponse from(Friendship f) {
        return new FriendRequestResponse(f.getId(),
                f.getRequester().getId(), f.getRequester().getUsername(),
                f.getAddressee().getId(), f.getAddressee().getUsername(),
                f.getStatus(), f.getCreatedAt());
    }
}
