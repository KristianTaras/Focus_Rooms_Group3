package hr.algebra.exception;

public class AvatarNotFoundException extends RuntimeException {
    public AvatarNotFoundException() {
        super("Profile image not found");
    }
}
