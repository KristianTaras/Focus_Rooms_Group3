package hr.algebra.exception;

// Only the invited user can accept or reject (403)
public class NotInvitationRecipientException extends RuntimeException {
    public NotInvitationRecipientException() {
        super("Only the invited user can respond to this invitation");
    }
}
