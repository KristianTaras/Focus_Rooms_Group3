package hr.algebra.controller;

import hr.algebra.config.StompPrincipal;
import hr.algebra.dto.ChatHistoryMessage;
import hr.algebra.dto.ChatMessage;
import hr.algebra.dto.SendMessageRequest;
import hr.algebra.dto.SocketErrorMessage;
import hr.algebra.exception.ChatException;
import hr.algebra.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatSocketControllerTest {

    private final ChatService chat = mock(ChatService.class);
    private final SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
    private final ChatSocketController controller = new ChatSocketController(chat, messaging);

    private final ChatMessage hello = new ChatMessage(ChatMessage.CHAT, 1L, 5L, 7L, "emma_w", "Bok",
            Instant.parse("2026-12-01T10:05:00Z"));

    @Test
    void send_broadcastsMessageToRoom() {
        when(chat.send(5L, 7L, "Bok")).thenReturn(hello);

        controller.send(5L, new SendMessageRequest("Bok"), new StompPrincipal(7L));

        verify(messaging).convertAndSend("/topic/rooms/5", hello);
    }

    @Test
    void history_isSentOnlyToTheAskingUser() {
        ChatHistoryMessage history = ChatHistoryMessage.of(5L, List.of(hello));
        when(chat.history(5L, 7L)).thenReturn(history);

        controller.history(5L, new StompPrincipal(7L));

        verify(messaging).convertAndSend("/topic/users/7/rooms/5", history);
    }

    @Test
    void chatError_isSentToTheUserErrorTopic() {
        controller.handleError(new ChatException("Message is empty"), new StompPrincipal(7L));

        verify(messaging).convertAndSend("/topic/users/7/errors", new SocketErrorMessage("Message is empty"));
    }
}
