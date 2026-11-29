package hr.algebra.event;

import hr.algebra.controller.RoomSocketController;
import hr.algebra.service.RoomPresence;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class RoomPresenceListener {

    private final RoomPresence presence;
    private final RoomSocketController socket;

    public RoomPresenceListener(RoomPresence presence, RoomSocketController socket) {
        this.presence = presence;
        this.socket = socket;
    }

    // Closed tab or lost connection: remove the user and tell the others
    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        presence.remove(event.getSessionId()).ifPresent(socket::broadcastPresence);
    }

    // Closed room: nobody is in it anymore
    @TransactionalEventListener
    public void onRoomClosed(RoomClosedEvent event) {
        presence.clearRoom(event.roomId());
    }
}
