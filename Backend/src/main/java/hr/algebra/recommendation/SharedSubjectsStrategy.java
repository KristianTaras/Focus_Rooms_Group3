package hr.algebra.recommendation;

import hr.algebra.model.Profile;
import hr.algebra.model.Subject;
import hr.algebra.repository.ProfileRepository;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// Users who study the same subjects; more shared subjects = better match
@Component
public class SharedSubjectsStrategy implements RecommendationStrategy {

    private final ProfileRepository profiles;

    public SharedSubjectsStrategy(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    public String key() {
        return "subjects";
    }

    @Override
    public List<Recommendation> recommend(Long userId) {
        Profile me = profiles.findById(userId).orElse(null);
        if (me == null || me.getSubjects().isEmpty()) {
            return List.of();
        }
        Set<Long> mySubjects = me.getSubjects().stream().map(Subject::getId).collect(Collectors.toSet());

        return profiles.findAll().stream()
                .filter(other -> !other.getId().equals(userId))
                .map(other -> {
                    List<String> shared = other.getSubjects().stream()
                            .filter(subject -> mySubjects.contains(subject.getId()))
                            .map(Subject::getName)
                            .sorted()
                            .toList();
                    return new Recommendation(other.getId(), shared.size(),
                            "Zajednički predmeti: " + String.join(", ", shared));
                })
                .filter(r -> r.score() > 0)
                .sorted(Comparator.comparingInt(Recommendation::score).reversed()
                        .thenComparing(Recommendation::userId))
                .toList();
    }
}
