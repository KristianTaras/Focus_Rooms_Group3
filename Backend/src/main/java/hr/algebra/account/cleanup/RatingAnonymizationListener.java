package hr.algebra.account.cleanup;

import hr.algebra.account.AccountDeletedEvent;
import hr.algebra.repository.RatingAnonymizationRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Observer - Tino (see FriendshipCleanupListener): keeps the scores, removes the user's comments.
// Rooms and chat messages are not touched: they point to the anonymized user row.
@Component
public class RatingAnonymizationListener {

    private final RatingAnonymizationRepository ratings;

    public RatingAnonymizationListener(RatingAnonymizationRepository ratings) { this.ratings = ratings; }

    @EventListener
    public void onAccountDeleted(AccountDeletedEvent event) {
        ratings.removeCommentsOf(event.userId());
    }
}
