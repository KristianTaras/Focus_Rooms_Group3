package hr.algebra.friend;

import hr.algebra.dto.FriendNotification;
import hr.algebra.dto.FriendRequestResponse;
import hr.algebra.exception.FriendRequestException;
import hr.algebra.exception.FriendRequestNotFoundException;
import hr.algebra.exception.FriendshipConflictException;
import hr.algebra.exception.NotRequestRecipientException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Friendship;
import hr.algebra.model.FriendshipStatus;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
import hr.algebra.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

// Changes friend requests (send, accept, reject). Reading lists is in FriendQueryService.
@Service
public class FriendRequestService {

    private final FriendshipRepository friendships;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public FriendRequestService(FriendshipRepository friendships, UserRepository users,
                                ApplicationEventPublisher events, Clock clock) {
        this.friendships = friendships;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public FriendRequestResponse send(Long requesterId, Long addresseeId) {
        if (requesterId.equals(addresseeId)) {
            throw new FriendRequestException("You cannot send a friend request to yourself");
        }
        User requester = users.findById(requesterId).orElseThrow(UserNotFoundException::new);
        User addressee = users.findById(addresseeId)
                .filter(User::isActive) // G3FR-363: no requests to deactivated or deleted accounts
                .orElseThrow(UserNotFoundException::new);

        List<Friendship> existing = friendships.findBetween(requesterId, addresseeId);
        rejectIfBlocked(existing, requesterId);

        // A request this user sent earlier and that was rejected is sent again (same row)
        Friendship request = existing.stream()
                .filter(f -> f.getRequester().getId().equals(requesterId))
                .findFirst()
                .map(f -> {
                    f.resend(clock.instant());
                    return f;
                })
                .orElseGet(() -> new Friendship(requester, addressee, clock.instant()));

        FriendRequestResponse response = FriendRequestResponse.from(friendships.save(request));
        events.publishEvent(new FriendRequestEvent(FriendNotification.FRIEND_REQUEST_RECEIVED, addresseeId, response));
        return response;
    }

    @Transactional
    public FriendRequestResponse accept(Long userId, Long requestId) {
        Friendship request = findForRecipient(userId, requestId);
        try {
            request.accept(clock.instant());
        } catch (IllegalStateException e) {
            throw new FriendshipConflictException(e.getMessage());
        }
        FriendRequestResponse response = FriendRequestResponse.from(request);
        events.publishEvent(new FriendRequestEvent(FriendNotification.FRIEND_REQUEST_ACCEPTED,
                request.getRequester().getId(), response));
        return response;
    }

    @Transactional
    public FriendRequestResponse reject(Long userId, Long requestId) {
        Friendship request = findForRecipient(userId, requestId);
        try {
            request.reject(clock.instant());
        } catch (IllegalStateException e) {
            throw new FriendshipConflictException(e.getMessage());
        }
        return FriendRequestResponse.from(request);
    }

    private void rejectIfBlocked(List<Friendship> existing, Long requesterId) {
        for (Friendship f : existing) {
            if (f.getStatus() == FriendshipStatus.ACCEPTED) {
                throw new FriendshipConflictException("You are already friends");
            }
            if (f.getStatus() == FriendshipStatus.PENDING) {
                throw new FriendshipConflictException(f.getRequester().getId().equals(requesterId)
                        ? "Friend request already sent"
                        : "This user has already sent you a friend request");
            }
        }
    }

    private Friendship findForRecipient(Long userId, Long requestId) {
        Friendship request = friendships.findById(requestId).orElseThrow(FriendRequestNotFoundException::new);
        if (!request.getAddressee().getId().equals(userId)) {
            throw new NotRequestRecipientException();
        }
        return request;
    }
}
