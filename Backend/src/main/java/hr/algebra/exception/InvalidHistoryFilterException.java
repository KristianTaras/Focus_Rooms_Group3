package hr.algebra.exception;

// Invalid filter for the room history (400)
public class InvalidHistoryFilterException extends RuntimeException {
    public InvalidHistoryFilterException(String message) {
        super(message);
    }
}
