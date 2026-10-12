package com.sofzenix.esign.modules.admin;

import java.util.List;

import com.sofzenix.esign.modules.admin.UserManagementService.UserSummary;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN')")
    public List<UserSummary> listUsers(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userManagementService.listUsers(actor);
    }
}
