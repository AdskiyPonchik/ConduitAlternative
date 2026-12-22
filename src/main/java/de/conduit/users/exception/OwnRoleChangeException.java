package de.conduit.users.exception;

public class OwnRoleChangeException extends RuntimeException {
    public OwnRoleChangeException() {
        super("You cannot change your own role");
    }
}
