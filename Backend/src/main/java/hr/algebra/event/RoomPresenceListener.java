package hr.algebra.event;

import hr.algebra.service.RoomDisconnectHandler;
import hr.algebra.service.RoomPresence;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class RoomPresenceListener {

    private final RoomPresence presence;
    private final RoomDisconnectHandler disconnects;

    public RoomPresenceListener(RoomPresence presence, RoomDisconnectHandler disconnects) {
        this.presence = presence;
        this.disconnects = disconnects;
    }

    // Closed tab or lost connection: remove the user after a short grace period (see RoomDisconnectHandler)
    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        disconnects.onDisconnect(event.getSessionId());
    }

    // Closed room: nobody is in it anymore
    @TransactionalEventListener
    public void onRoomClosed(RoomClosedEvent event) {
        presence.clearRoom(event.roomId());
    }
}
