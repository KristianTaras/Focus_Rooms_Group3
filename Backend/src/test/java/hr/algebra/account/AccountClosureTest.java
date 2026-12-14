package hr.algebra.account;

import hr.algebra.exception.AccountStateException;
import hr.algebra.model.AccountStatus;
import hr.algebra.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// Factory Method: each closure creates its own event type, the shared flow publishes it
class AccountClosureTest {

    private static final Instant NOW = Instant.parse("2026-12-14T18:00:00Z");

    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private User user() {
        User user = new User();
        user.setId(7L);
        user.setEmail("emma.wilson@example.com");
        user.setUsername("emma_w");
        user.setPasswordHash("hash");
        return user;
    }

    @Test
    void deactivation_createsAndPublishesDeactivatedEvent() {
        User user = user();

        AccountEvent event = new DeactivationClosure(events, clock).close(user);

        assertThat(event).isEqualTo(new AccountDeactivatedEvent(7L, NOW));
        assertThat(user.getStatus()).isEqualTo(AccountStatus.DEACTIVATED);
        verify(events).publishEvent(event);
    }

    @Test
    void deletion_createsAndPublishesDeletedEvent() {
        User user = user();

        AccountEvent event = new DeletionClosure(events, clock).close(user);

        assertThat(event).isEqualTo(new AccountDeletedEvent(7L, NOW));
        assertThat(user.getStatus()).isEqualTo(AccountStatus.DELETED);
        verify(events).publishEvent(event);
    }

    @Test
    void invalidTransition_publishesNothing() {
        User user = user();
        user.deactivate();

        assertThatThrownBy(() -> new DeactivationClosure(events, clock).close(user))
                .isInstanceOf(AccountStateException.class);
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void newClosureType_onlyNeedsANewSubclass() {
        record AccountBannedEvent(Long userId, Instant at) implements AccountEvent {}
        AccountClosure ban = new AccountClosure(events, clock) {
            @Override protected void apply(User user) { user.deactivate(); }
            @Override protected AccountEvent createEvent(Long userId, Instant at) { return new AccountBannedEvent(userId, at); }
        };

        assertThat(ban.close(user())).isInstanceOf(AccountBannedEvent.class);
    }
}
