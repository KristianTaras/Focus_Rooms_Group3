package hr.algebra.exception;

// Only the user who received the request can accept or reject it (403)
public class NotRequestRecipientException extends RuntimeException {
    public NotRequestRecipientException() {
        super("Only the recipient can respond to this friend request");
    }
}
