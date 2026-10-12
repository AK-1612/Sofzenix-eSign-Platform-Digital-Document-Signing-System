package com.sofzenix.esign.modules.auth;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UserProfile user) {

    public static AuthResponse from(PlatformUser user, String accessToken) {
        UUID organizationId = user.getOrganization() == null ? null : user.getOrganization().getId();
        String organizationName = user.getOrganization() == null ? null : user.getOrganization().getName();
        return new AuthResponse(
                accessToken,
                "Bearer",
                new UserProfile(
                        user.getId(),
                        organizationId,
                        organizationName,
                        user.getFullName(),
                        user.getEmail(),
                        user.getRole()));
    }

    public record UserProfile(
            UUID id,
            UUID organizationId,
            String organizationName,
            String fullName,
            String email,
            UserRole role) {
    }
}
