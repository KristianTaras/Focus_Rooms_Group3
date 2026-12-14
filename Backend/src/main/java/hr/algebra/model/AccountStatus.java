package hr.algebra.model;

// ACTIVE: normal account; DEACTIVATED: hidden and cannot log in until reactivated;
// DELETED: personal data removed and the user row anonymized (kept so rooms, ratings and messages stay consistent)
public enum AccountStatus {
    ACTIVE,
    DEACTIVATED,
    DELETED
}
