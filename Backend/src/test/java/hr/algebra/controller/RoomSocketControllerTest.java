package hr.algebra.controller;

import hr.algebra.config.StompPrincipal;
import hr.algebra.dto.ParticipantResponse;
import hr.algebra.dto.PresenceMessage;
import hr.algebra.dto.SocketErrorMessage;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.service.RoomJoinService;
import hr.algebra.service.RoomPresence;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoomSocketControllerTest {

    private final RoomJoinService joins = mock(RoomJoinService.class);
    private final RoomPresence presence = new RoomPresence();
    private final SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
    private final RoomSocketController controller = new RoomSocketController(joins, presence, messaging);

    private final ParticipantResponse emma = new ParticipantResponse(7L, "emma_w");

    private SimpMessageHeaderAccessor session(String id) {
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create();
        headers.setSessionId(id);
        return headers;
    }

    @Test
    void join_addsPresenceAndBroadcastsToRoom() {
        when(joins.join(5L, 7L)).thenReturn(emma);

        controller.join(5L, new StompPrincipal(7L), session("s1"));

        assertThat(presence.online(5L)).containsExactly(emma);
        verify(messaging).convertAndSend("/topic/rooms/5", PresenceMessage.of(5L, List.of(emma)));
    }

    @Test
    void leave_removesPresenceAndBroadcasts() {
        presence.add("s1", 5L, emma);

        controller.leave(5L, session("s1"));

        assertThat(presence.online(5L)).isEmpty();
        verify(messaging).convertAndSend("/topic/rooms/5", PresenceMessage.of(5L, List.of()));
    }

    @Test
    void joinError_isSentToTheUserErrorTopic() {
        controller.handleError(new RoomJoinException("Room is not active"), new StompPrincipal(7L));

        verify(messaging).convertAndSend("/topic/users/7/errors", new SocketErrorMessage("Room is not active"));
    }
}
