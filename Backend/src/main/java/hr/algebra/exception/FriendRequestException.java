package hr.algebra.exception;

// Invalid friend request, e.g. sent to yourself (400)
public class FriendRequestException extends RuntimeException {
    public FriendRequestException(String message) {
        super(message);
    }
}
