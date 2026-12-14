package hr.algebra.account;

import hr.algebra.model.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

// Anonymizes the account; listeners of AccountDeletedEvent remove the rest of the personal data
@Component
public class DeletionClosure extends AccountClosure {

    public DeletionClosure(ApplicationEventPublisher events, Clock clock) {
        super(events, clock);
    }

    @Override
    protected void apply(User user) {
        user.anonymize();
    }

    @Override
    protected AccountEvent createEvent(Long userId, Instant at) {
        return new AccountDeletedEvent(userId, at);
    }
}
