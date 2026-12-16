package hr.algebra.exception;

public class NotAdminException extends RuntimeException {
    public NotAdminException() {
        super("Only an administrator can see all rooms");
    }
}
