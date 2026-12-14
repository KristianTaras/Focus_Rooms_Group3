package hr.algebra.account;

import hr.algebra.model.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

// Hides the account; all data stays so it can be reactivated later
@Component
public class DeactivationClosure extends AccountClosure {

    public DeactivationClosure(ApplicationEventPublisher events, Clock clock) {
        super(events, clock);
    }

    @Override
    protected void apply(User user) {
        user.deactivate();
    }

    @Override
    protected AccountEvent createEvent(Long userId, Instant at) {
        return new AccountDeactivatedEvent(userId, at);
    }
}
