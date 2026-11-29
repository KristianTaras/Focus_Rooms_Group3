package hr.algebra.controller;

import hr.algebra.config.StompPrincipal;
import hr.algebra.dto.ParticipantResponse;
import hr.algebra.dto.PresenceMessage;
import hr.algebra.dto.SocketErrorMessage;
import hr.algebra.event.RoomClosedNotifier;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.service.RoomJoinService;
import hr.algebra.service.RoomPresence;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

// Client sends to /app/rooms/{roomId}/join and /app/rooms/{roomId}/leave,
// and listens on /topic/rooms/{roomId} for presence and room events
@Controller
public class RoomSocketController {

    private final RoomJoinService joins;
    private final RoomPresence presence;
    private final SimpMessagingTemplate messaging;

    public RoomSocketController(RoomJoinService joins, RoomPresence presence, SimpMessagingTemplate messaging) {
        this.joins = joins;
        this.presence = presence;
        this.messaging = messaging;
    }

    public static String errorTopic(Principal user) {
        return "/topic/users/" + user.getName() + "/errors";
    }

    @MessageMapping("/rooms/{roomId}/join")
    public void join(@DestinationVariable Long roomId, Principal user, SimpMessageHeaderAccessor headers) {
        ParticipantResponse participant = joins.join(roomId, ((StompPrincipal) user).getUserId());
        presence.add(headers.getSessionId(), roomId, participant);
        broadcastPresence(roomId);
    }

    @MessageMapping("/rooms/{roomId}/leave")
    public void leave(@DestinationVariable Long roomId, SimpMessageHeaderAccessor headers) {
        presence.remove(headers.getSessionId());
        broadcastPresence(roomId);
    }

    public void broadcastPresence(Long roomId) {
        messaging.convertAndSend(RoomClosedNotifier.topic(roomId), PresenceMessage.of(roomId, presence.online(roomId)));
    }

    @MessageExceptionHandler({RoomJoinException.class, UserNotFoundException.class})
    public void handleError(RuntimeException ex, Principal user) {
        messaging.convertAndSend(errorTopic(user), new SocketErrorMessage(ex.getMessage()));
    }
}
