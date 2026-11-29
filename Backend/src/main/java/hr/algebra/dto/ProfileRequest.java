package hr.algebra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ProfileRequest(
        @NotBlank(message = "First name is required") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 100) String lastName,
        @NotBlank(message = "Study program is required") @Size(max = 100) String studyProgram,
        @NotNull(message = "Study year is required")
        @Min(value = 1, message = "Study year must be between 1 and 5")
        @Max(value = 5, message = "Study year must be between 1 and 5") Integer studyYear,
        @NotEmpty(message = "Select at least one subject") Set<Long> subjectIds
) {}
