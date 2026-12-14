package hr.algebra.recommendation;

import hr.algebra.dto.RecommendationResponse;
import hr.algebra.exception.UnknownRecommendationBasisException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Profile;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.StudyGroupInvitationRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// "Ljudi koje možda poznaješ" (G3FR-369).
// Strategy: picks the algorithm by the ?basis= the user chose.
// Decorator: wraps the chosen strategy with the filters every recommendation needs.
@Service
@Transactional(readOnly = true)
public class RecommendationService {

    public static final int DEFAULT_LIMIT = 5;
    public static final int MAX_LIMIT = 20;

    private final Map<String, RecommendationStrategy> strategies;
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final UserSettingsRepository settings;
    private final FriendshipRepository friendships;
    private final StudyGroupInvitationRepository invitations;

    public RecommendationService(List<RecommendationStrategy> strategies, UserRepository users,
                                 ProfileRepository profiles, UserSettingsRepository settings,
                                 FriendshipRepository friendships, StudyGroupInvitationRepository invitations) {
        this.strategies = strategies.stream()
                .collect(Collectors.toMap(RecommendationStrategy::key, Function.identity()));
        this.users = users;
        this.profiles = profiles;
        this.settings = settings;
        this.friendships = friendships;
        this.invitations = invitations;
    }

    public List<RecommendationResponse> recommend(Long userId, String basis, Integer limit) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
        RecommendationStrategy strategy = strategies.get(basis);
        if (strategy == null) {
            throw new UnknownRecommendationBasisException();
        }

        // Decorators: same interface as the strategy, each one adds one filter
        RecommendationStrategy filtered = new VisibleActiveUsersDecorator(
                new ExcludeKnownPeopleDecorator(strategy, friendships, invitations),
                users, settings);

        int max = limit == null ? DEFAULT_LIMIT : Math.min(MAX_LIMIT, Math.max(1, limit));
        return filtered.recommend(userId).stream()
                .limit(max)
                .map(this::toResponse)
                .toList();
    }

    private RecommendationResponse toResponse(Recommendation r) {
        User user = users.findById(r.userId()).orElseThrow(UserNotFoundException::new);
        Profile profile = profiles.findById(r.userId()).orElse(null);
        if (profile == null) {
            return new RecommendationResponse(user.getId(), user.getUsername(), null, null, null, null, r.reason());
        }
        return new RecommendationResponse(user.getId(), user.getUsername(), profile.getFirstName(),
                profile.getLastName(), profile.getStudyProgram(), profile.getStudyYear(), r.reason());
    }
}
