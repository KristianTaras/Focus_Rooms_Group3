package hr.algebra.friend;

import hr.algebra.dto.FriendNotification;
import hr.algebra.dto.FriendRequestResponse;
import hr.algebra.model.FriendshipStatus;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FriendNotifierTest {

    @Test
    void notification_isSentToTheRecipientTopic() {
        SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
        FriendRequestResponse request = new FriendRequestResponse(1L, 7L, "emma_w", 8L, "james_c",
                FriendshipStatus.PENDING, Instant.parse("2026-12-06T10:00:00Z"));

        new FriendNotifier(messaging).onFriendRequest(
                new FriendRequestEvent(FriendNotification.FRIEND_REQUEST_RECEIVED, 8L, request));

        verify(messaging).convertAndSend("/topic/users/8/notifications",
                new FriendNotification(FriendNotification.FRIEND_REQUEST_RECEIVED, request));
    }
}
