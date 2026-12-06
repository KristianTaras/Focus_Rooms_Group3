package hr.algebra.image;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// Minimal byte arrays with real image signatures (enough for format detection)
public final class TestImages {

    private TestImages() {}

    public static byte[] png() {
        return withPadding(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
    }

    public static byte[] jpeg() {
        return withPadding(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
    }

    public static byte[] gif() {
        return withPadding("GIF89a".getBytes(StandardCharsets.US_ASCII));
    }

    public static byte[] webp() {
        return withPadding(new byte[]{'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P'});
    }

    public static byte[] text() {
        return "this is not an image".getBytes(StandardCharsets.US_ASCII);
    }

    // RIFF container that is not WEBP (e.g. a WAV sound file)
    public static byte[] wav() {
        return withPadding(new byte[]{'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'A', 'V', 'E'});
    }

    public static byte[] pngOfSize(int size) {
        byte[] bytes = new byte[size];
        System.arraycopy(png(), 0, bytes, 0, 8);
        return bytes;
    }

    private static byte[] withPadding(byte[] header) {
        return Arrays.copyOf(header, header.length + 32);
    }
}
