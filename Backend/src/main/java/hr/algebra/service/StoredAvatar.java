package hr.algebra.service;

import java.time.Instant;

public record StoredAvatar(Long userId, String contentType, byte[] data, Instant updatedAt) {}
