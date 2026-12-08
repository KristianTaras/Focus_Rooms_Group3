package hr.algebra.invitation;

import hr.algebra.dto.InvitationNotification;
import hr.algebra.friend.FriendNotifier;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// In-app notification about a new invitation (WebSocket), sent only after the room and invitations are saved.
// S (Single Responsibility): RoomInvitationService saves invitations, this class only delivers notifications.
@Component
public class InvitationNotifier {

    private final SimpMessagingTemplate messaging;

    public InvitationNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @TransactionalEventListener
    public void onInvitation(RoomInvitationEvent event) {
        messaging.convertAndSend(FriendNotifier.topic(event.recipientId()),
                new InvitationNotification(InvitationNotification.ROOM_INVITATION_RECEIVED, event.invitation()));
    }
}
