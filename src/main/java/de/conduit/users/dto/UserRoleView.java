package de.conduit.users.dto;

import de.conduit.users.UserRole;

public record UserRoleView(String username, UserRole role) {
}
