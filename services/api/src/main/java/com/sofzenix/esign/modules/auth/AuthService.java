package com.sofzenix.esign.modules.auth;

import com.sofzenix.esign.modules.audit.AuditEventType;
import com.sofzenix.esign.modules.audit.AuditService;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final OrganizationRepository organizationRepository;
    private final PlatformUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            OrganizationRepository organizationRepository,
            PlatformUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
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

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        auditService.record(user.getOrganization(), user, AuditEventType.USER_LOGIN, "user", user.getId());
        return AuthResponse.from(user, jwtService.createAccessToken(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    // ── Request records (owned here to avoid circular dependency with AuthController) ──

    public record RegisterRequest(
            @NotBlank @Size(max = 200) String organizationName,
            @NotBlank @Size(max = 200) String fullName,
            @Email @NotBlank @Size(max = 320) String email,
            @Size(max = 40) String mobile,
            @NotBlank @Size(min = 8, max = 120) String password) {
    }

    public record LoginRequest(
            @Email @NotBlank @Size(max = 320) String email,
            @NotBlank @Size(max = 120) String password) {
    }
}
