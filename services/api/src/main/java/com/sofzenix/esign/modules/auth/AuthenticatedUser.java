package com.sofzenix.esign.modules.auth;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID organizationId,
        String email,
        UserRole role) {
}
