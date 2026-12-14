package hr.algebra.studygroup;

import hr.algebra.account.AccountDeletedEvent;
import hr.algebra.repository.StudyGroupInvitationRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Listens to the same event as Tino's cleanup listeners (G3FR-363):
// pending study group invitations of a deleted account are removed
@Component
public class StudyGroupInvitationCleanupListener {

    private final StudyGroupInvitationRepository invitations;

    public StudyGroupInvitationCleanupListener(StudyGroupInvitationRepository invitations) {
        this.invitations = invitations;
    }

    @EventListener
    public void onAccountDeleted(AccountDeletedEvent event) {
        invitations.deletePendingInvolving(event.userId());
    }
}
