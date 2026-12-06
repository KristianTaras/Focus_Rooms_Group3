package hr.algebra.exception;

public class ImageTooLargeException extends RuntimeException {
    public ImageTooLargeException() {
        super("Image must be at most 8 MB");
    }
}
