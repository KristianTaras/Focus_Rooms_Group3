package hr.algebra.exception;

public class NotFriendsException extends RuntimeException {
    public NotFriendsException() {
        super("You are not friends");
    }
}
