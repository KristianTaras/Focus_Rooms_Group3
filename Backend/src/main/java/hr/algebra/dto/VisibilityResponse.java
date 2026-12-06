package hr.algebra.dto;

import hr.algebra.model.ProfileVisibility;

public record VisibilityResponse(Long userId, ProfileVisibility visibility) {}
