package hr.algebra.recommendation;

import java.util.List;

// Design pattern: Strategy (behavioral) – Grga (G3FR-369).
// "People you may know" can be calculated in several ways (shared subjects, same study programme,
// mutual friends). Each way is one interchangeable algorithm behind this interface; the user picks
// one in the sidebar and RecommendationService uses it without knowing how it works.
// A new way of recommending is a new class, the service does not change.
public interface RecommendationStrategy {

    // Name used in the URL, e.g. ?basis=subjects
    String key();

    // Candidates for the user, best first. Filtering out friends, private profiles etc. is not
    // the strategy's job – the decorators do that.
    List<Recommendation> recommend(Long userId);
}
