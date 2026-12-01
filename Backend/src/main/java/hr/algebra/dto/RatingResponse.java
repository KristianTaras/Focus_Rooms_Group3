package hr.algebra.dto;

import hr.algebra.model.Rating;

import java.time.Instant;

public record RatingResponse(long id, long roomId, long userId, int score, String comment, Instant createdAt) {
    public static RatingResponse from(Rating r) {
        return new RatingResponse(r.getId(), r.getRoom().getId(), r.getUser().getId(), r.getScore(),
                r.getComment(), r.getCreatedAt());
    }
}
