package hr.algebra.controller;

import hr.algebra.config.StompPrincipal;
import hr.algebra.dto.SendMessageRequest;
import hr.algebra.dto.SocketErrorMessage;
import hr.algebra.event.RoomClosedNotifier;
import hr.algebra.exception.ChatException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.service.ChatService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

// Client sends a chat message to /app/rooms/{roomId}/messages (everyone on /topic/rooms/{roomId} gets it)
// and, after joining, asks for earlier messages on /app/rooms/{roomId}/history
// (the answer goes to /topic/users/{userId}/rooms/{roomId})
@Controller
public class ChatSocketController {

    private final ChatService chat;
    private final SimpMessagingTemplate messaging;

    public ChatSocketController(ChatService chat, SimpMessagingTemplate messaging) {
        this.chat = chat;
        this.messaging = messaging;
    }

    @MessageMapping("/rooms/{roomId}/messages")
    public void send(@DestinationVariable Long roomId, SendMessageRequest request, Principal user) {
        Long userId = ((StompPrincipal) user).getUserId();
        messaging.convertAndSend(RoomClosedNotifier.topic(roomId), chat.send(roomId, userId, request.content()));
    }

    @MessageMapping("/rooms/{roomId}/history")
    public void history(@DestinationVariable Long roomId, Principal user) {
        Long userId = ((StompPrincipal) user).getUserId();
        messaging.convertAndSend(RoomSocketController.stateTopic(userId, roomId), chat.history(roomId, userId));
    }

    @MessageExceptionHandler({ChatException.class, UserNotFoundException.class})
    public void handleError(RuntimeException ex, Principal user) {
        messaging.convertAndSend(RoomSocketController.errorTopic(user), new SocketErrorMessage(ex.getMessage()));
    }
}
