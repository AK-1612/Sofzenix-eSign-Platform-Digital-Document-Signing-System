package com.sofzenix.esign.modules.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;
import com.sofzenix.esign.modules.notifications.EmailNotificationService;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OrganizationRepository organizationRepository;
    private final PlatformUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final EmailNotificationService emailNotificationService;

    public AuthService(
            OrganizationRepository organizationRepository,
            PlatformUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            EmailNotificationService emailNotificationService) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.emailNotificationService = emailNotificationService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        Organization organization = organizationRepository.save(new Organization(request.organizationName()));
        PlatformUser user = userRepository.save(new PlatformUser(
                organization,
                request.fullName(),
                email,
                request.mobile(),
                passwordEncoder.encode(request.password()),
                UserRole.ORGANIZATION_ADMIN));

        auditService.record(organization, user, AuditEventType.USER_REGISTERED, "user", user.getId());
        return AuthResponse.from(user, jwtService.createAccessToken(user));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        PlatformUser user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidCredentialsException();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        if (user.isMfaEnabled()) {
            if (request.otpCode() == null || request.otpCode().isBlank()) {
                String otp = generateSixDigitOtp();
                user.setOtpChallenge(sha256(otp), Instant.now().plus(10, ChronoUnit.MINUTES));
                emailNotificationService.sendEmail(
                        user.getEmail(),
                        "Sofzenix eSign MFA Verification Code",
                        "Your login verification code is: " + otp + " (valid for 10 minutes).");
                return AuthResponse.mfaChallenge(user);
            }
            verifyOtpInternal(user, request.otpCode());
            user.clearOtpChallenge();
        }

        auditService.record(user.getOrganization(), user, AuditEventType.USER_LOGIN, "user", user.getId());
        return AuthResponse.from(user, jwtService.createAccessToken(user));
    }

    @Transactional
    public void logout(AuthenticatedUser actor) {
        if (actor == null || actor.userId() == null) {
            return;
        }
        userRepository.findById(actor.userId()).ifPresent(user ->
                auditService.record(user.getOrganization(), user, AuditEventType.USER_LOGOUT, "user", user.getId()));
    }

    @Transactional
    public ChallengeResponse sendOtp(AuthenticatedUser actor, SendOtpRequest request) {
        PlatformUser user = userRepository.findById(actor.userId())
                .orElseThrow(InvalidCredentialsException::new);

        String otp = generateSixDigitOtp();
        user.setOtpChallenge(sha256(otp), Instant.now().plus(10, ChronoUnit.MINUTES));

        String channel = request.channel() == null ? "EMAIL" : request.channel().trim().toUpperCase(java.util.Locale.ROOT);
        if ("EMAIL".equals(channel)) {
            emailNotificationService.sendEmail(
                    user.getEmail(),
                    "Sofzenix eSign Verification OTP",
                    "Your verification code is: " + otp + " (expires in 10 minutes).");
        }

        return new ChallengeResponse("OTP dispatched via " + channel, channel, otp);
    }

    @Transactional
    public AuthResponse.UserProfile verifyOtp(AuthenticatedUser actor, VerifyOtpRequest request) {
        PlatformUser user = userRepository.findById(actor.userId())
                .orElseThrow(InvalidCredentialsException::new);

        verifyOtpInternal(user, request.otpCode());
        user.clearOtpChallenge();

        String channel = request.channel() == null ? "EMAIL" : request.channel().trim().toUpperCase(java.util.Locale.ROOT);
        if ("MOBILE".equals(channel)) {
            user.markMobileVerified();
        } else {
            user.markEmailVerified();
        }

        auditService.record(user.getOrganization(), user, AuditEventType.OTP_VERIFIED, "user", user.getId());
        return AuthResponse.UserProfile.from(user);
    }

    @Transactional
    public ChallengeResponse forgotPassword(ForgotPasswordRequest request) {
        String email = normalizeEmail(request.email());
        PlatformUser user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return new ChallengeResponse("If an account exists, a password reset token has been sent.", "EMAIL", null);
        }

        String resetToken = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(java.util.Locale.ROOT);
        user.setResetToken(sha256(resetToken), Instant.now().plus(30, ChronoUnit.MINUTES));
        emailNotificationService.sendEmail(
                user.getEmail(),
                "Sofzenix eSign Password Reset",
                "Use this reset token to set a new password: " + resetToken + " (valid for 30 minutes).");

        return new ChallengeResponse("Password reset token sent to your email.", "EMAIL", resetToken);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String email = normalizeEmail(request.email());
        PlatformUser user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getResetTokenHash() == null
                || user.getResetTokenExpiresAt() == null
                || user.getResetTokenExpiresAt().isBefore(Instant.now())
                || !user.getResetTokenHash().equals(sha256(request.token().trim()))) {
            throw new InvalidCredentialsException();
        }

        user.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        auditService.record(user.getOrganization(), user, AuditEventType.PASSWORD_RESET, "user", user.getId());
    }

    @Transactional
    public AuthResponse.UserProfile toggleMfa(AuthenticatedUser actor, MfaToggleRequest request) {
        PlatformUser user = userRepository.findById(actor.userId())
                .orElseThrow(InvalidCredentialsException::new);

        user.setMfaEnabled(request.enabled());
        auditService.record(user.getOrganization(), user, AuditEventType.MFA_UPDATED, "user", user.getId());
        return AuthResponse.UserProfile.from(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse.UserProfile profile(AuthenticatedUser actor) {
        PlatformUser user = userRepository.findById(actor.userId())
                .orElseThrow(InvalidCredentialsException::new);
        return AuthResponse.UserProfile.from(user);
    }

    private void verifyOtpInternal(PlatformUser user, String otpCode) {
        if (user.getOtpCodeHash() == null
                || user.getOtpExpiresAt() == null
                || user.getOtpExpiresAt().isBefore(Instant.now())
                || !user.getOtpCodeHash().equals(sha256(otpCode.trim()))) {
            throw new InvalidCredentialsException();
        }
    }

    private String generateSixDigitOtp() {
        return String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 200) String organizationName,
            @NotBlank @Size(max = 200) String fullName,
            @Email @NotBlank @Size(max = 320) String email,
            @Size(max = 40) String mobile,
            @NotBlank @Size(min = 8, max = 120) String password) {
    }

    public record LoginRequest(
            @Email @NotBlank @Size(max = 320) String email,
            @NotBlank @Size(max = 120) String password,
            @Size(max = 12) String otpCode) {

        public LoginRequest(String email, String password) {
            this(email, password, null);
        }
    }

    public record SendOtpRequest(String channel) {
    }

    public record VerifyOtpRequest(
            @NotBlank @Size(max = 12) String otpCode,
            String channel) {
    }

    public record ForgotPasswordRequest(
            @Email @NotBlank @Size(max = 320) String email) {
    }

    public record ResetPasswordRequest(
            @Email @NotBlank @Size(max = 320) String email,
            @NotBlank @Size(max = 64) String token,
            @NotBlank @Size(min = 8, max = 120) String newPassword) {
    }

    public record MfaToggleRequest(boolean enabled) {
    }

    public record ChallengeResponse(String message, String channel, String devCode) {
    }
}
