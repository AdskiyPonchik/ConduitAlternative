package de.conduit.images.exception;

public class ImageTooLargeException extends RuntimeException {
    public ImageTooLargeException() {
        super("The image must not be larger than 2 MB");
    }
}
