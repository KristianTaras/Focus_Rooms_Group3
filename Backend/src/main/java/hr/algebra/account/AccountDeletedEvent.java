package hr.algebra.account;

import java.time.Instant;

public record AccountDeletedEvent(Long userId, Instant at) implements AccountEvent {}
