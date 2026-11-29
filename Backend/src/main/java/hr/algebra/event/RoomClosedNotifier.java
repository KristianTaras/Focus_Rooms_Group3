package hr.algebra.event;

import hr.algebra.dto.RoomEventMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Tells every participant subscribed to the room that it is closed,
// only after the CLOSED status is committed to the database
@Component
public class RoomClosedNotifier {

    private final SimpMessagingTemplate messaging;

    public RoomClosedNotifier(SimpMessagingTemplate messaging) { this.messaging = messaging; }

    public static String topic(Long roomId) {
        return "/topic/rooms/" + roomId;
    }

    @TransactionalEventListener
    public void onRoomClosed(RoomClosedEvent event) {
        messaging.convertAndSend(topic(event.roomId()), RoomEventMessage.closed(event.roomId(), event.closedAt()));
    }
}
