package hr.algebra.account;

import hr.algebra.exception.AccountStateException;
import hr.algebra.model.User;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;

// #Design pattern: Factory Method (creational) - Tino
// Problem: deactivating and deleting an account follow the same flow (change the account,
//   then announce what happened), but each produces a different event object.
// Solution: the common flow lives here in close(); each subclass overrides the factory method
//   createEvent() and decides which AccountEvent is created. close() works only with the
//   AccountEvent interface, so a new kind of closure (e.g. temporary ban) is just a new subclass.
public abstract class AccountClosure {

    private final ApplicationEventPublisher events;
    private final Clock clock;

    protected AccountClosure(ApplicationEventPublisher events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    public final AccountEvent close(User user) {
        Instant now = clock.instant();
        try {
            apply(user);
        } catch (IllegalStateException e) {
            throw new AccountStateException(e.getMessage());
        }
        AccountEvent event = createEvent(user.getId(), now);
        events.publishEvent(event);
        return event;
    }

    // Changes the account itself (status, personal data)
    protected abstract void apply(User user);

    // Factory method: the subclass chooses the concrete event
    protected abstract AccountEvent createEvent(Long userId, Instant at);
}
