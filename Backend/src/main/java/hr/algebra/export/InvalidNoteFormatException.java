package hr.algebra.export;

public class InvalidNoteFormatException extends RuntimeException {
    public InvalidNoteFormatException(String format) {
        super("Unknown note format: " + format);
    }
}