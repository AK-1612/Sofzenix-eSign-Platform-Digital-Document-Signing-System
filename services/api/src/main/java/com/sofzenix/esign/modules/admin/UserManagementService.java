package com.sofzenix.esign.modules.admin;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.sofzenix.esign.modules.audit.AuditEventRecord;
import com.sofzenix.esign.modules.audit.AuditEventRepository;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.DuplicateEmailException;
import com.sofzenix.esign.modules.auth.Organization;
import com.sofzenix.esign.modules.auth.OrganizationRepository;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;
import com.sofzenix.esign.modules.auth.UserRole;
import com.sofzenix.esign.modules.auth.UserStatus;
import com.sofzenix.esign.modules.documents.DocumentRepository;
import com.sofzenix.esign.modules.documents.DocumentService;
import com.sofzenix.esign.modules.webhooks.ApiKeyRepository;
import com.sofzenix.esign.modules.webhooks.WebhookSubscriptionRepository;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserManagementService {

    private final PlatformUserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final DocumentRepository documentRepository;
    private final AuditEventRepository auditEventRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final WebhookSubscriptionRepository webhookSubscriptionRepository;
    private final AdminBannerRepository bannerRepository;
    private final DocumentService documentService;

    public UserManagementService(
            PlatformUserRepository userRepository,
            OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder,
            DocumentRepository documentRepository,
            AuditEventRepository auditEventRepository,
            ApiKeyRepository apiKeyRepository,
            WebhookSubscriptionRepository webhookSubscriptionRepository,
            AdminBannerRepository bannerRepository,
            DocumentService documentService) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.documentRepository = documentRepository;
        this.auditEventRepository = auditEventRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.webhookSubscriptionRepository = webhookSubscriptionRepository;
        this.bannerRepository = bannerRepository;
        this.documentService = documentService;
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listUsers(AuthenticatedUser actor) {
        return userRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(UserSummary::from)
                .toList();
    }

    @Transactional
    public UserSummary createUser(AuthenticatedUser actor, CreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        UserRole role = request.role() != null ? request.role() : UserRole.BUSINESS_USER;
        if (role == UserRole.SUPER_ADMIN && actor.role() != UserRole.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Super Admins can assign SUPER_ADMIN");
        }
        Organization org = organizationRepository.findById(actor.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));

        PlatformUser created = userRepository.save(new PlatformUser(
                org,
                request.fullName().trim(),
                email,
                request.mobile() != null && !request.mobile().isBlank() ? request.mobile().trim() : null,
                passwordEncoder.encode(request.password()),
                role));
        return UserSummary.from(created);
    }

    @Transactional
    public UserSummary updateRole(AuthenticatedUser actor, UUID userId, UserRole role) {
        if (role == UserRole.SUPER_ADMIN && actor.role() != UserRole.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Super Admins can assign SUPER_ADMIN");
        }
        PlatformUser target = requireOrgUser(actor, userId);
        target.updateRole(role);
        return UserSummary.from(target);
    }

    @Transactional
    public UserSummary updateStatus(AuthenticatedUser actor, UUID userId, UserStatus status) {
        if (actor.userId().equals(userId) && status != UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot suspend your own account");
        }
        PlatformUser target = requireOrgUser(actor, userId);
        target.updateStatus(status);
        return UserSummary.from(target);
    }

    @Transactional(readOnly = true)
    public AdminOverview getOverview(AuthenticatedUser actor) {
        Organization org = organizationRepository.findById(actor.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        long userCount = userRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId()).size();
        long documentCount = documentRepository.countByOrganization_Id(actor.organizationId());
        long storageBytes = documentRepository.sumSizeBytesByOrganizationId(actor.organizationId());
        long activeApiKeys = apiKeyRepository.findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(actor.organizationId()).size();
        long activeWebhooks = webhookSubscriptionRepository.findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(actor.organizationId()).size();
        long auditEvents = auditEventRepository.countByOrganization_Id(actor.organizationId());
        return new AdminOverview(
                org.getId(),
                org.getName(),
                org.getStatus().name(),
                userCount,
                documentCount,
                storageBytes,
                activeApiKeys,
                activeWebhooks,
                auditEvents);
    }

    @Transactional(readOnly = true)
    public List<DocumentService.DocumentSummary> listDocuments(AuthenticatedUser actor) {
        return documentService.list(actor, null);
    }

    @Transactional(readOnly = true)
    public List<AuditLogEntry> listAuditLogs(AuthenticatedUser actor) {
        return auditEventRepository.findTop50ByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(AuditLogEntry::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BannerSummary> listBanners(AuthenticatedUser actor) {
        return bannerRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(BannerSummary::from)
                .toList();
    }

    @Transactional
    public BannerSummary createBanner(AuthenticatedUser actor, CreateBannerRequest request) {
        Organization org = organizationRepository.findById(actor.organizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        AdminBannerRecord banner = bannerRepository.save(new AdminBannerRecord(org, request.title().trim(), request.message().trim()));
        return BannerSummary.from(banner);
    }

    @Transactional
    public void deactivateBanner(AuthenticatedUser actor, UUID bannerId) {
        AdminBannerRecord banner = bannerRepository.findById(bannerId)
                .filter(b -> b.getOrganization() != null && b.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Banner not found"));
        banner.deactivate();
    }

    private PlatformUser requireOrgUser(AuthenticatedUser actor, UUID userId) {
        return userRepository.findById(userId)
                .filter(u -> u.getOrganization() != null && u.getOrganization().getId().equals(actor.organizationId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 200) String fullName,
            @NotBlank @Email @Size(max = 320) String email,
            @Size(max = 40) String mobile,
            @NotBlank @Size(min = 8, max = 120) String password,
            UserRole role) {}

    public record UpdateRoleRequest(@NotNull UserRole role) {}

    public record UpdateStatusRequest(@NotNull UserStatus status) {}

    public record CreateBannerRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 1000) String message) {}

    public record AdminOverview(
            UUID organizationId,
            String organizationName,
            String organizationStatus,
            long totalUsers,
            long totalDocuments,
            long storageBytes,
            long activeApiKeys,
            long activeWebhooks,
            long totalAuditEvents) {}

    public record AuditLogEntry(
            UUID id,
            String eventType,
            String resourceType,
            UUID resourceId,
            String ipAddress,
            Instant createdAt) {

        static AuditLogEntry from(AuditEventRecord r) {
            return new AuditLogEntry(r.getId(), r.getEventType().name(), r.getResourceType(), r.getResourceId(), r.getIpAddress(), r.getCreatedAt());
        }
    }

    public record BannerSummary(UUID id, String title, String message, boolean active, Instant createdAt) {
        public static BannerSummary from(AdminBannerRecord b) {
            return new BannerSummary(b.getId(), b.getTitle(), b.getMessage(), b.isActive(), b.getCreatedAt());
        }
    }

    public record UserSummary(
            UUID id,
            String fullName,
            String email,
            String mobile,
            UserRole role,
            UserStatus status,
            Instant createdAt) {

        static UserSummary from(PlatformUser user) {
            return new UserSummary(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getMobile(),
                    user.getRole(),
                    user.getStatus(),
                    user.getCreatedAt());
        }
    }
}
