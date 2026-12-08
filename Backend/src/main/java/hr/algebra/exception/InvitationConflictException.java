package hr.algebra.exception;

// Invitation already answered or the room is already closed (409)
public class InvitationConflictException extends RuntimeException {
    public InvitationConflictException(String message) {
        super(message);
    }
}
