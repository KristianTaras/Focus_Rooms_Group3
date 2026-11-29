package hr.algebra.service;

import hr.algebra.controller.RoomSocketController;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// When a connection drops, the user stays in the room for a short grace period.
// If they reconnect and join again in that time, the others never see them leave.
@Component
public class RoomDisconnectHandler {

    private final ScheduledExecutorService executor;
    private final RoomPresence presence;
    private final RoomSocketController socket;
    private final long graceMs;

    public RoomDisconnectHandler(ScheduledExecutorService executor, RoomPresence presence,
                                 RoomSocketController socket,
                                 @Value("${rooms.reconnect-grace-ms:10000}") long graceMs) {
        this.executor = executor;
        this.presence = presence;
        this.socket = socket;
        this.graceMs = graceMs;
    }

    public void onDisconnect(String sessionId) {
        if (graceMs <= 0) {
            removeNow(sessionId);
        } else {
            executor.schedule(() -> removeNow(sessionId), graceMs, TimeUnit.MILLISECONDS);
        }
    }

    void removeNow(String sessionId) {
        presence.remove(sessionId).ifPresent(socket::broadcastPresence);
    }
}
