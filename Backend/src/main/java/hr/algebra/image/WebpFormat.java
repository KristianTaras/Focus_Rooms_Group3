package hr.algebra.image;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

// WEBP is "RIFF" + 4 bytes of size + "WEBP", so it overrides matches() but keeps the same contract
@Component
public class WebpFormat extends SignatureImageFormat {

    private static final byte[] WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    public WebpFormat() {
        super("image/webp", 'R', 'I', 'F', 'F');
    }

    @Override
    public boolean matches(byte[] bytes) {
        return super.matches(bytes) && startsWith(bytes, 8, WEBP);
    }
}
