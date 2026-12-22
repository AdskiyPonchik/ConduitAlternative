package de.conduit.images;

import de.conduit.images.exception.ImageTooLargeException;
import de.conduit.images.exception.InvalidImageException;

import java.util.Arrays;

/**
 * Detects the format from the first bytes. The file name and the declared type come from the client.
 */
final class ImageFormat {
    static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private ImageFormat() {
    }

    static String contentTypeOf(byte[] content) {
        if (content.length > MAX_BYTES) {
            throw new ImageTooLargeException();
        }
        if (startsWith(content, JPEG)) {
            return "image/jpeg";
        }
        if (startsWith(content, PNG)) {
            return "image/png";
        }
        throw new InvalidImageException("The file must be a JPEG or PNG image");
    }

    private static boolean startsWith(byte[] content, byte[] signature) {
        return content.length > signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
