package hr.algebra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Same password rules as registration (8-20 characters)
public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required") String currentPassword,
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 20, message = "New password must be between 8 and 20 characters") String newPassword
) {}
