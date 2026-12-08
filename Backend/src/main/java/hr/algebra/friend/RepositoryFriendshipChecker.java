package hr.algebra.friend;

import hr.algebra.model.FriendshipStatus;
import hr.algebra.repository.FriendshipRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Friends = an ACCEPTED friendship in either direction (a pending request is not enough)
@Component
public class RepositoryFriendshipChecker implements FriendshipChecker {

    private final FriendshipRepository friendships;

    public RepositoryFriendshipChecker(FriendshipRepository friendships) {
        this.friendships = friendships;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean areFriends(Long userA, Long userB) {
        return friendships.findBetween(userA, userB).stream()
                .anyMatch(f -> f.getStatus() == FriendshipStatus.ACCEPTED);
    }
}
