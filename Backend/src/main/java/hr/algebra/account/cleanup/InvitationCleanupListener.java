package hr.algebra.account.cleanup;

import hr.algebra.account.AccountDeletedEvent;
import hr.algebra.repository.InvitationCleanupRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Observer - Tino (see FriendshipCleanupListener): a deleted user can no longer answer room invitations
@Component
public class InvitationCleanupListener {

    private final InvitationCleanupRepository invitations;

    public InvitationCleanupListener(InvitationCleanupRepository invitations) { this.invitations = invitations; }

    @EventListener
    public void onAccountDeleted(AccountDeletedEvent event) {
        invitations.deletePendingFor(event.userId());
    }
}
