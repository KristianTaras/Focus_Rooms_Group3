package hr.algebra.event;

import hr.algebra.dto.RoomEventMessage;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RoomClosedNotifierTest {

    @Test
    void roomClosed_isSentToTheRoomTopic() {
        SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
        Instant at = Instant.parse("2026-12-01T10:30:00Z");

        new RoomClosedNotifier(messaging).onRoomClosed(new RoomClosedEvent(5L, at));

        verify(messaging).convertAndSend("/topic/rooms/5", RoomEventMessage.closed(5L, at));
    }
}
