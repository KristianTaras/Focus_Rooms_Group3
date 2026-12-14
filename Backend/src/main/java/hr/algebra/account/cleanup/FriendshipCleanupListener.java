package hr.algebra.account.cleanup;

import hr.algebra.account.AccountDeletedEvent;
import hr.algebra.repository.FriendshipRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// #Design pattern: Observer (behavioral) - Tino
// Problem: when an account is deleted, several independent parts of the system must react
//   (friendships, profile data, ratings, invitations). If AccountFacade called each of them
//   directly, it would have to know about all of them and change every time a new part is added.
// Solution: AccountClosure (the subject) only publishes an AccountDeletedEvent. Every listener in
//   this package is an observer that subscribes with @EventListener and cleans up its own data.
//   A new reaction is a new listener class; the publisher does not change.
//   The listeners run in the same transaction as the deletion, so the data stays consistent.
@Component
public class FriendshipCleanupListener {

    private final FriendshipRepository friendships;

    public FriendshipCleanupListener(FriendshipRepository friendships) { this.friendships = friendships; }

    // The deleted user disappears from every friend list and pending request
    @EventListener
    public void onAccountDeleted(AccountDeletedEvent event) {
        friendships.deleteAllInvolving(event.userId());
    }
}
