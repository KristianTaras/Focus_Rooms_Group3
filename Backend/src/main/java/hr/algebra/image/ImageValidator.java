package hr.algebra.image;

import hr.algebra.exception.ImageTooLargeException;
import hr.algebra.exception.InvalidImageException;
import org.springframework.stereotype.Component;

import java.util.List;

// #Primjena S - Single responsibility principle
// This class has one job: decide whether uploaded bytes are an allowed image.
// It does not store anything and knows nothing about HTTP or the database.
//
// #Primjena O - Open/closed principle
// Allowed formats come in as a list of ImageFormat beans. Supporting a new format
// (e.g. AVIF) means adding a new ImageFormat class; this class does not change.
@Component
public class ImageValidator {

    // Same limits as a Discord avatar: PNG, JPG, GIF or WEBP, at most 8 MB
    public static final long MAX_SIZE_BYTES = 8L * 1024 * 1024;

    private final List<ImageFormat> formats;

    public ImageValidator(List<ImageFormat> formats) { this.formats = formats; }

    // Returns the real MIME type, read from the file content (the client's Content-Type is not trusted)
    public String validate(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new InvalidImageException("Image file is empty");
        }
        if (bytes.length > MAX_SIZE_BYTES) {
            throw new ImageTooLargeException();
        }
        return formats.stream()
                .filter(format -> format.matches(bytes))
                .map(ImageFormat::mimeType)
                .findFirst()
                .orElseThrow(() -> new InvalidImageException("Only PNG, JPG, GIF and WEBP images are allowed"));
    }
}
