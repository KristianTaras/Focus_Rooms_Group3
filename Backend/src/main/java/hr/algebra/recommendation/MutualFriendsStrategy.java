package hr.algebra.recommendation;

import hr.algebra.model.Friendship;
import hr.algebra.repository.FriendshipRepository;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Friends of my friends; more mutual friends = better match
@Component
public class MutualFriendsStrategy implements RecommendationStrategy {

    private final FriendshipRepository friendships;

    public MutualFriendsStrategy(FriendshipRepository friendships) {
        this.friendships = friendships;
    }

    @Override
    public String key() {
        return "friends";
    }

    @Override
    public List<Recommendation> recommend(Long userId) {
        Set<Long> myFriends = friendIds(userId);
        Map<Long, Integer> mutualCount = new HashMap<>();

        for (Long friendId : myFriends) {
            for (Long candidate : friendIds(friendId)) {
                if (!candidate.equals(userId) && !myFriends.contains(candidate)) {
                    mutualCount.merge(candidate, 1, Integer::sum);
                }
            }
        }

        return mutualCount.entrySet().stream()
                .map(e -> new Recommendation(e.getKey(), e.getValue(), "Zajednički prijatelji: " + e.getValue()))
                .sorted(Comparator.comparingInt(Recommendation::score).reversed()
                        .thenComparing(Recommendation::userId))
                .toList();
    }

    private Set<Long> friendIds(Long userId) {
        return friendships.findAcceptedFor(userId).stream()
                .map(f -> otherSide(f, userId))
                .collect(Collectors.toSet());
    }

    private static Long otherSide(Friendship f, Long userId) {
        return f.getRequester().getId().equals(userId) ? f.getAddressee().getId() : f.getRequester().getId();
    }
}
