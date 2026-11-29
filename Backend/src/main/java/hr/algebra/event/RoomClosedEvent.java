package hr.algebra.event;

import java.time.Instant;

// Published when a room is closed; rating and transcript features can listen to it
public record RoomClosedEvent(Long roomId, Instant closedAt) {}
