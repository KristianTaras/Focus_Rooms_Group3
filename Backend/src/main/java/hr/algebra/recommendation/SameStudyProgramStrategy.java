package hr.algebra.recommendation;

import hr.algebra.model.Profile;
import hr.algebra.repository.ProfileRepository;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

// Users on the same study programme; the same year of study comes first
@Component
public class SameStudyProgramStrategy implements RecommendationStrategy {

    private final ProfileRepository profiles;

    public SameStudyProgramStrategy(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    public String key() {
        return "program";
    }

    @Override
    public List<Recommendation> recommend(Long userId) {
        Profile me = profiles.findById(userId).orElse(null);
        if (me == null || me.getStudyProgram() == null) {
            return List.of();
        }

        return profiles.findAll().stream()
                .filter(other -> !other.getId().equals(userId))
                .filter(other -> me.getStudyProgram().equalsIgnoreCase(other.getStudyProgram()))
                .map(other -> {
                    boolean sameYear = other.getStudyYear() == me.getStudyYear();
                    String reason = "Isti studij: " + other.getStudyProgram()
                            + (sameYear ? ", " + other.getStudyYear() + ". godina" : "");
                    return new Recommendation(other.getId(), sameYear ? 2 : 1, reason);
                })
                .sorted(Comparator.comparingInt(Recommendation::score).reversed()
                        .thenComparing(Recommendation::userId))
                .toList();
    }
}
