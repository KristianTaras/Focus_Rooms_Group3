package hr.algebra.recommendation;

import java.util.List;

// Design pattern: Decorator (structural) – Grga (G3FR-369).
// Every strategy needs the same clean-up of its results: leave out people you already know,
// private profiles and deactivated accounts. Instead of copying that into each strategy (or making a
// subclass for every combination), a decorator wraps ANY strategy, is itself a strategy, and only
// removes candidates. Decorators can be stacked: new A(new B(strategy)).
public abstract class RecommendationDecorator implements RecommendationStrategy {

    protected final RecommendationStrategy inner;

    protected RecommendationDecorator(RecommendationStrategy inner) {
        this.inner = inner;
    }

    @Override
    public String key() {
        return inner.key();
    }

    @Override
    public List<Recommendation> recommend(Long userId) {
        return inner.recommend(userId).stream()
                .filter(r -> keep(userId, r.userId()))
                .toList();
    }

    // Whether the candidate stays in the list
    protected abstract boolean keep(Long userId, Long candidateId);
}
