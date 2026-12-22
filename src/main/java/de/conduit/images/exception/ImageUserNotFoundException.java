package de.conduit.images.exception;

public class ImageUserNotFoundException extends RuntimeException {
    public ImageUserNotFoundException() {
        super("Current user no longer exists");
    }
}
