package de.conduit.users;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Reads the caller's role from the database on every check. The JWT carries no role,
 * so a role change applies to tokens that were issued earlier.
 */
@Component
public class UserRoles {
    private final UserRepository users;

    public UserRoles(UserRepository users) {
        this.users = users;
    }

    public boolean isAdmin(UUID userId) {
        return roleOf(userId) == UserRole.ADMIN;
    }

    public boolean canModerateComments(UUID userId) {
        UserRole role = roleOf(userId);
        return role == UserRole.ADMIN || role == UserRole.MODERATOR;
    }

    /**
     * {@code USER} for an unknown account: it has no additional rights.
     */
    private UserRole roleOf(UUID userId) {
        return users.findRoleById(userId).orElse(UserRole.USER);
    }
}
