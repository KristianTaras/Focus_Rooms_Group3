package hr.algebra.exception;

public class DuplicateRatingException extends RuntimeException {
    public DuplicateRatingException() {
        super("You have already rated this room");
    }
}
