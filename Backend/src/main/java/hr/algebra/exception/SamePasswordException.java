package hr.algebra.exception;

public class SamePasswordException extends RuntimeException {
    public SamePasswordException() {
        super("New password must be different from the current one");
    }
}
