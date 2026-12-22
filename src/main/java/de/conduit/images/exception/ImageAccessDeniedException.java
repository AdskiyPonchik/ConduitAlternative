package de.conduit.images.exception;

public class ImageAccessDeniedException extends RuntimeException {
    public ImageAccessDeniedException() {
        super("You do not have permission to change this image");
    }
}
