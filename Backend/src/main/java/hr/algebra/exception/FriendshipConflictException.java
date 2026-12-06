package hr.algebra.exception;

// Request already exists, users are already friends, or the request is no longer pending (409)
public class FriendshipConflictException extends RuntimeException {
    public FriendshipConflictException(String message) {
        super(message);
    }
}
