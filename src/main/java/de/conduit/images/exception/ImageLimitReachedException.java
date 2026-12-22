package de.conduit.images.exception;

public class ImageLimitReachedException extends RuntimeException {
    public ImageLimitReachedException() {
        super("You have reached the limit of 100 uploaded images. Delete some of them first.");
    }
}
