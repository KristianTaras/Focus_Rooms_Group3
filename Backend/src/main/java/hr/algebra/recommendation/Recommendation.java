package hr.algebra.recommendation;

// One recommended user: the higher the score, the better the match; reason is shown on the card
public record Recommendation(Long userId, int score, String reason) {}
