package hr.algebra.friend;

import hr.algebra.dto.FriendNotification;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Delivers friend notifications over WebSocket, only after the change is saved
@Component
public class FriendNotifier {

    private final SimpMessagingTemplate messaging;

    public FriendNotifier(SimpMessagingTemplate messaging) { this.messaging = messaging; }

    public static String topic(Long userId) {
        return "/topic/users/" + userId + "/notifications";
    }

    @TransactionalEventListener
    public void onFriendRequest(FriendRequestEvent event) {
        messaging.convertAndSend(topic(event.recipientId()), new FriendNotification(event.type(), event.request()));
    }
}
