package hr.algebra.account;

import java.time.Instant;

// Product of the Factory Method in AccountClosure: what happened to which account and when
public interface AccountEvent {

    Long userId();

    Instant at();
}
