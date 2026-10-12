package com.sofzenix.esign.modules.admin;

import com.sofzenix.esign.modules.admin.DashboardService.DashboardSummary;
import com.sofzenix.esign.modules.auth.AuthenticatedUser;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORGANIZATION_ADMIN', 'BUSINESS_USER', 'INDIVIDUAL_USER')")
    public DashboardSummary summary(@AuthenticationPrincipal AuthenticatedUser actor) {
        return dashboardService.summarize(actor);
    }
}
