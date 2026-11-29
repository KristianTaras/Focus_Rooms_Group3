package hr.algebra.config;

import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StompAuthInterceptorTest {

    private final UserRepository users = mock(UserRepository.class);
    private final StompAuthInterceptor interceptor = new StompAuthInterceptor(users);

    private StompHeaderAccessor accessor(StompCommand command, String userId) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (userId != null) accessor.setNativeHeader(StompAuthInterceptor.USER_ID_HEADER, userId);
        accessor.setLeaveMutable(true);
        return accessor;
    }

    private Message<byte[]> message(StompHeaderAccessor accessor) {
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void connect_withKnownUser_setsPrincipal() {
        when(users.existsById(7L)).thenReturn(true);
        StompHeaderAccessor accessor = accessor(StompCommand.CONNECT, "7");

        interceptor.preSend(message(accessor), null);

        assertThat(accessor.getUser()).isInstanceOf(StompPrincipal.class);
        assertThat(((StompPrincipal) accessor.getUser()).getUserId()).isEqualTo(7L);
    }

    @Test
    void connect_withoutHeader_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(message(accessor(StompCommand.CONNECT, null)), null))
                .isInstanceOf(MessagingException.class).hasMessageContaining("Missing userId");
    }

    @Test
    void connect_withInvalidHeader_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(message(accessor(StompCommand.CONNECT, "abc")), null))
                .isInstanceOf(MessagingException.class).hasMessageContaining("Invalid userId");
    }

    @Test
    void connect_withUnknownUser_isRejected() {
        when(users.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> interceptor.preSend(message(accessor(StompCommand.CONNECT, "99")), null))
                .isInstanceOf(MessagingException.class).hasMessageContaining("Unknown user");
    }

    @Test
    void sendWithoutConnect_isRejected() {
        assertThatThrownBy(() -> interceptor.preSend(message(accessor(StompCommand.SEND, null)), null))
                .isInstanceOf(MessagingException.class).hasMessageContaining("Not authenticated");
    }

    @Test
    void subscribeWithPrincipal_isAllowed() {
        StompHeaderAccessor accessor = accessor(StompCommand.SUBSCRIBE, null);
        accessor.setUser(new StompPrincipal(7L));

        assertThat(interceptor.preSend(message(accessor), null)).isNotNull();
    }
}
