package hr.algebra.dto;

import jakarta.validation.constraints.NotNull;

public record SendFriendRequest(@NotNull(message = "Addressee is required") Long addresseeId) {}
