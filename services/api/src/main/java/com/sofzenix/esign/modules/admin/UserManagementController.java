package com.sofzenix.esign.modules.admin;

import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.admin.UserManagementService.AdminOverview;
import com.sofzenix.esign.modules.admin.UserManagementService.AuditLogEntry;
import com.sofzenix.esign.modules.admin.UserManagementService.BannerSummary;
import com.sofzenix.esign.modules.admin.UserManagementService.CreateBannerRequest;
import com.sofzenix.esign.modules.admin.UserManagementService.CreateUserRequest;
import com.sofzenix.esign.modules.admin.UserManagementService.UpdateRoleRequest;
import com.sofzenix.esign.modules.admin.UserManagementService.UpdateStatusRequest;
import com.sofzenix.esign.modules.admin.UserManagementService.UserSummary;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.documents.DocumentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public AdminOverview overview(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.getOverview(actor);
    }

    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public List<DocumentService.DocumentSummary> listDocuments(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.listDocuments(actor);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public List<AuditLogEntry> listAuditLogs(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.listAuditLogs(actor);
    }

    @GetMapping("/banners")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public List<BannerSummary> listBanners(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.listBanners(actor);
    }

    @PostMapping("/banners")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public BannerSummary createBanner(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateBannerRequest request) {
        return userManagementService.createBanner(actor, request);
    }

    @DeleteMapping("/banners/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public void deactivateBanner(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id) {
        userManagementService.deactivateBanner(actor, id);
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public List<UserSummary> listUsers(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.listUsers(actor);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public UserSummary createUser(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody CreateUserRequest request) {
        return userManagementService.createUser(actor, request);
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public UserSummary updateRole(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest request) {
        return userManagementService.updateRole(actor, id, request.role());
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public UserSummary updateStatus(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest request) {
        return userManagementService.updateStatus(actor, id, request.status());
    }
}
