package hr.algebra.dto;

import jakarta.validation.constraints.NotBlank;

public record AccountPasswordRequest(@NotBlank(message = "Password is required") String password) {}
