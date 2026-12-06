package hr.algebra.image;

import org.springframework.stereotype.Component;

@Component
public class JpegFormat extends SignatureImageFormat {
    public JpegFormat() {
        super("image/jpeg", 0xFF, 0xD8, 0xFF);
    }
}
