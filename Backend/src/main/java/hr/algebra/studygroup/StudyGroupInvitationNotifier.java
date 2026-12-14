package hr.algebra.studygroup;

import hr.algebra.dto.StudyGroupNotification;
import hr.algebra.friend.FriendNotifier;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// In-app notification (WebSocket), sent only after the invitation is saved – same mechanism as US-15
@Component
public class StudyGroupInvitationNotifier {

    private final SimpMessagingTemplate messaging;

    public StudyGroupInvitationNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @TransactionalEventListener
    public void onInvitation(StudyGroupInvitationEvent event) {
        messaging.convertAndSend(FriendNotifier.topic(event.notifyUserId()),
                new StudyGroupNotification(event.type(), event.invitation()));
    }
}
