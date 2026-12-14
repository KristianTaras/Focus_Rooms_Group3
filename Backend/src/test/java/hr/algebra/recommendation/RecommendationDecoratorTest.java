package hr.algebra.recommendation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Unit tests (G3FR-369) without a database: a fake strategy wrapped in fake decorators
class RecommendationDecoratorTest {

    private static RecommendationStrategy fixed(List<Recommendation> result) {
        return new RecommendationStrategy() {
            @Override
            public String key() {
                return "fake";
            }

            @Override
            public List<Recommendation> recommend(Long userId) {
                return result;
            }
        };
    }

    // Decorator that removes one candidate
    private static RecommendationDecorator without(RecommendationStrategy inner, long removed) {
        return new RecommendationDecorator(inner) {
            @Override
            protected boolean keep(Long userId, Long candidateId) {
                return candidateId != removed;
            }
        };
    }

    private static final List<Recommendation> CANDIDATES = List.of(
            new Recommendation(2L, 3, "a"), new Recommendation(3L, 2, "b"), new Recommendation(4L, 1, "c"));

    @Test
    void decoratorFiltersAndKeepsTheOrder() {
        RecommendationStrategy decorated = without(fixed(CANDIDATES), 3L);

        assertThat(decorated.recommend(1L)).extracting(Recommendation::userId).containsExactly(2L, 4L);
    }

    @Test
    void decoratorsCanBeStacked() {
        RecommendationStrategy decorated = without(without(fixed(CANDIDATES), 3L), 2L);

        assertThat(decorated.recommend(1L)).extracting(Recommendation::userId).containsExactly(4L);
    }

    @Test
    void decoratorLooksLikeTheStrategyItWraps() {
        RecommendationStrategy decorated = without(fixed(CANDIDATES), 99L);

        assertThat(decorated.key()).isEqualTo("fake");
        assertThat(decorated.recommend(1L)).isEqualTo(CANDIDATES);
    }
}
