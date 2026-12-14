package hr.algebra.friend;

import hr.algebra.dto.FriendRelation;
import hr.algebra.dto.FriendRelationResponse;
import hr.algebra.dto.FriendRequestResponse;
import hr.algebra.dto.FriendResponse;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

// Read-only views of friendships (lists and the relation between two users)
@Service
@Transactional(readOnly = true)
public class FriendQueryService {

    private final FriendshipRepository friendships;
    private final UserRepository users;

    public FriendQueryService(FriendshipRepository friendships, UserRepository users) {
        this.friendships = friendships;
        this.users = users;
    }

    public List<FriendRequestResponse> received(Long userId) {
        requireUser(userId);
        return friendships.findByAddresseeIdAndStatusOrderByCreatedAtDesc(userId, FriendshipStatus.PENDING)
                .stream().map(FriendRequestResponse::from).toList();
    }

    public List<FriendRequestResponse> sent(Long userId) {
        requireUser(userId);
        return friendships.findByRequesterIdAndStatusOrderByCreatedAtDesc(userId, FriendshipStatus.PENDING)
                .stream().map(FriendRequestResponse::from).toList();
    }

    public List<FriendResponse> friends(Long userId) {
        requireUser(userId);
        return friendships.findAcceptedFor(userId).stream()
                .map(f -> otherUser(f, userId))
                .filter(User::isActive) // G3FR-363: deactivated friends are hidden until they come back
                .map(u -> new FriendResponse(u.getId(), u.getUsername()))
                .sorted(Comparator.comparing(FriendResponse::username, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public FriendRelationResponse relation(Long userId, Long otherUserId) {
        requireUser(userId);
        requireUser(otherUserId);
        FriendRelation relation = FriendRelation.NONE;
        for (Friendship f : friendships.findBetween(userId, otherUserId)) {
            if (f.getStatus() == FriendshipStatus.ACCEPTED) {
                relation = FriendRelation.FRIENDS;
                break;
            }
            if (f.getStatus() == FriendshipStatus.PENDING) {
                relation = f.getRequester().getId().equals(userId)
                        ? FriendRelation.REQUEST_SENT
                        : FriendRelation.REQUEST_RECEIVED;
            }
        }
        return new FriendRelationResponse(userId, otherUserId, relation);
    }

    private static User otherUser(Friendship f, Long userId) {
        return f.getRequester().getId().equals(userId) ? f.getAddressee() : f.getRequester();
    }

    private void requireUser(Long userId) {
        if (!users.existsById(userId)) {
            throw new UserNotFoundException();
        }
    }
}
