package hr.algebra.dto;

import hr.algebra.model.AccountStatus;

public record AccountStatusResponse(Long userId, AccountStatus status) {}
