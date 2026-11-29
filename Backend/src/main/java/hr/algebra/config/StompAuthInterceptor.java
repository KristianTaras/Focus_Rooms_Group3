package hr.algebra.config;

import hr.algebra.repository.UserRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

// Authenticates the WebSocket connection. Until token login exists, the client sends
// its user id in the STOMP CONNECT header "userId"; unknown users are rejected.
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    public static final String USER_ID_HEADER = "userId";

    private final UserRepository users;

    public StompAuthInterceptor(UserRepository users) { this.users = users; }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            accessor.setUser(new StompPrincipal(authenticate(accessor.getFirstNativeHeader(USER_ID_HEADER))));
        } else if ((command == StompCommand.SEND || command == StompCommand.SUBSCRIBE)
                && accessor.getUser() == null) {
            throw new MessagingException("Not authenticated");
        }
        return message;
    }

    private Long authenticate(String header) {
        if (header == null || header.isBlank()) {
            throw new MessagingException("Missing userId header");
        }
        long userId;
        try {
            userId = Long.parseLong(header.trim());
        } catch (NumberFormatException e) {
            throw new MessagingException("Invalid userId header");
        }
        if (!users.existsById(userId)) {
            throw new MessagingException("Unknown user");
        }
        return userId;
    }
}
