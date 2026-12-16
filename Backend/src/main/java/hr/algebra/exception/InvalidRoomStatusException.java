package hr.algebra.exception;

public class InvalidRoomStatusException extends RuntimeException {
    public InvalidRoomStatusException(String status) {
        super("Unknown room status: " + status);
    }
}
