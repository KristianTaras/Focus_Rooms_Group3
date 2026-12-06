package hr.algebra.image;

import org.springframework.stereotype.Component;

// "GIF8" (covers GIF87a and GIF89a)
@Component
public class GifFormat extends SignatureImageFormat {
    public GifFormat() {
        super("image/gif", 'G', 'I', 'F', '8');
    }
}
