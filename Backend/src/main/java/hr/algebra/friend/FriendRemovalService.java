package hr.algebra.friend;

import hr.algebra.dto.FriendNotification;
import hr.algebra.dto.FriendRequestResponse;
import hr.algebra.exception.FriendRequestException;
import hr.algebra.exception.NotFriendsException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Removes a friendship for both users at once (G3FR-366).
// Kept apart from FriendRequestService: that class handles requests, this one ends an existing friendship.
@Service
public class FriendRemovalService {

    private final FriendshipRepository friendships;
    private final UserRepository users;
    private final ApplicationEventPublisher events;

    public FriendRemovalService(FriendshipRepository friendships, UserRepository users,
                                ApplicationEventPublisher events) {
        this.friendships = friendships;
        this.users = users;
        this.events = events;
    }

    @Transactional
    public void remove(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new FriendRequestException("You cannot remove yourself");
        }
        if (!users.existsById(userId) || !users.existsById(friendId)) {
            throw new UserNotFoundException();
        }

        List<Friendship> between = friendships.findBetween(userId, friendId);
        Friendship accepted = between.stream()
                .filter(f -> f.getStatus() == FriendshipStatus.ACCEPTED)
                .findFirst()
                .orElseThrow(NotFriendsException::new);

        FriendRequestResponse removed = FriendRequestResponse.from(accepted);
        // Every row between the two users goes (also old rejected requests), so they can start again from zero
        friendships.deleteAll(between);

        // #Design pattern: Observer (behavioral) - Tino
        // This service is the subject: it only publishes FRIEND_REMOVED and does not know who reacts.
        // FriendNotifier (observer, @TransactionalEventListener) sends it to the other user over WebSocket
        // after the deletion is saved; a new reaction would be a new listener, this class stays the same.
        events.publishEvent(new FriendRequestEvent(FriendNotification.FRIEND_REMOVED, friendId, removed));
    }
}
