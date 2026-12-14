package hr.algebra.account;

import java.time.Instant;

public record AccountDeactivatedEvent(Long userId, Instant at) implements AccountEvent {}
