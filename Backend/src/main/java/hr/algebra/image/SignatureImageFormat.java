package hr.algebra.image;

// Base for formats recognised by a fixed byte signature at the start of the file
public abstract class SignatureImageFormat implements ImageFormat {

    private final byte[] signature;
    private final String mimeType;

    protected SignatureImageFormat(String mimeType, int... signature) {
        this.mimeType = mimeType;
        this.signature = new byte[signature.length];
        for (int i = 0; i < signature.length; i++) {
            this.signature[i] = (byte) signature[i];
        }
    }

    protected static boolean startsWith(byte[] bytes, int offset, byte[] expected) {
        if (bytes == null || bytes.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (bytes[offset + i] != expected[i]) return false;
        }
        return true;
    }

    @Override
    public boolean matches(byte[] bytes) {
        return startsWith(bytes, 0, signature);
    }

    @Override
    public String mimeType() {
        return mimeType;
    }
}
