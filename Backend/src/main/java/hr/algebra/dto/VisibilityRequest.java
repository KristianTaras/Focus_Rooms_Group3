package hr.algebra.dto;

import hr.algebra.model.ProfileVisibility;
import jakarta.validation.constraints.NotNull;

public record VisibilityRequest(@NotNull(message = "Visibility is required") ProfileVisibility visibility) {}
