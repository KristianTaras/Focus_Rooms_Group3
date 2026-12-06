package hr.algebra.image;

import hr.algebra.exception.ImageTooLargeException;
import hr.algebra.exception.InvalidImageException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageValidatorTest {

    private final ImageValidator validator = new ImageValidator(
            List.of(new PngFormat(), new JpegFormat(), new GifFormat(), new WebpFormat()));

    @Test
    void allowedFormats_returnTheirRealMimeType() {
        assertThat(validator.validate(TestImages.png())).isEqualTo("image/png");
        assertThat(validator.validate(TestImages.jpeg())).isEqualTo("image/jpeg");
        assertThat(validator.validate(TestImages.gif())).isEqualTo("image/gif");
        assertThat(validator.validate(TestImages.webp())).isEqualTo("image/webp");
    }

    @Test
    void textFile_isRejected() {
        assertThatThrownBy(() -> validator.validate(TestImages.text()))
                .isInstanceOf(InvalidImageException.class)
                .hasMessage("Only PNG, JPG, GIF and WEBP images are allowed");
    }

    @Test
    void riffFileThatIsNotWebp_isRejected() {
        assertThatThrownBy(() -> validator.validate(TestImages.wav())).isInstanceOf(InvalidImageException.class);
    }

    @Test
    void emptyOrMissingFile_isRejected() {
        assertThatThrownBy(() -> validator.validate(new byte[0]))
                .isInstanceOf(InvalidImageException.class).hasMessage("Image file is empty");
        assertThatThrownBy(() -> validator.validate(null)).isInstanceOf(InvalidImageException.class);
    }

    @Test
    void tooShortFile_isRejectedWithoutError() {
        assertThatThrownBy(() -> validator.validate(new byte[]{(byte) 0x89}))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void imageExactlyAtLimit_isAccepted() {
        assertThat(validator.validate(TestImages.pngOfSize((int) ImageValidator.MAX_SIZE_BYTES))).isEqualTo("image/png");
    }

    @Test
    void imageOverLimit_isRejected() {
        assertThatThrownBy(() -> validator.validate(TestImages.pngOfSize((int) ImageValidator.MAX_SIZE_BYTES + 1)))
                .isInstanceOf(ImageTooLargeException.class)
                .hasMessage("Image must be at most 8 MB");
    }

    @Test
    void newFormat_canBeAddedWithoutChangingTheValidator() {
        ImageFormat bmp = new SignatureImageFormat("image/bmp", 'B', 'M') {};
        ImageValidator withBmp = new ImageValidator(List.of(new PngFormat(), bmp));

        assertThat(withBmp.validate(new byte[]{'B', 'M', 0, 0})).isEqualTo("image/bmp");
    }
}
