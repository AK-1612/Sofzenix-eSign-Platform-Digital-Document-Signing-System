package com.sofzenix.esign.modules.auth;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        boolean mfaRequired,
        UserProfile user) {

    public static AuthResponse from(PlatformUser user, String accessToken) {
        return new AuthResponse(accessToken, "Bearer", false, UserProfile.from(user));
    }

    public static AuthResponse mfaChallenge(PlatformUser user) {
        return new AuthResponse(null, "Bearer", true, UserProfile.from(user));
    }

    public record UserProfile(
            UUID id,
            UUID organizationId,
            String organizationName,
            String fullName,
            String email,
            UserRole role,
            boolean emailVerified,
            boolean mobileVerified,
            boolean mfaEnabled) {

        public static UserProfile from(PlatformUser user) {
            UUID organizationId = user.getOrganization() == null ? null : user.getOrganization().getId();
            String organizationName = user.getOrganization() == null ? null : user.getOrganization().getName();
            return new UserProfile(
                    user.getId(),
                    organizationId,
                    organizationName,
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole(),
                    user.isEmailVerified(),
                    user.isMobileVerified(),
                    user.isMfaEnabled());
        }
    }
}
