package hr.algebra.invitation;

import hr.algebra.exception.InvalidRoomException;
import hr.algebra.friend.FriendshipChecker;
import hr.algebra.model.Room;
import hr.algebra.model.User;
import org.springframework.stereotype.Component;

// The host can invite only their friends ("odabir prijatelja iz liste")
@Component
public class FriendsOnlyInviteeRule implements InviteeRule {

    private final FriendshipChecker friendships;

    public FriendsOnlyInviteeRule(FriendshipChecker friendships) {
        this.friendships = friendships;
    }

    @Override
    public void check(Room room, User invitee) {
        if (!friendships.areFriends(room.getHost().getId(), invitee.getId())) {
            throw new InvalidRoomException("You can only invite your friends");
        }
    }
}
