package hr.algebra.image;

// #Primjena L - Liskov substitution principle
// Contract for every image format: matches() only looks at the file bytes and never throws,
// mimeType() is a valid image MIME type. ImageValidator works with any implementation
// (PNG, JPEG, GIF, WEBP) without knowing which one it is, so each one can replace another.
public interface ImageFormat {

    // True if the bytes start with this format's signature ("magic number")
    boolean matches(byte[] bytes);

    String mimeType();
}
