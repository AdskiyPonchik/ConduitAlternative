package de.conduit.users.exception;

public class AdminRequiredException extends RuntimeException {
    public AdminRequiredException() {
        super("Only an administrator can do this");
    }
}
