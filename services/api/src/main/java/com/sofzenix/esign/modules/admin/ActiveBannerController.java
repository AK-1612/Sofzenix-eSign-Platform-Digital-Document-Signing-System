package com.sofzenix.esign.modules.admin;

import java.util.List;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/banners")
public class ActiveBannerController {

    private final AdminBannerRepository bannerRepository;

    public ActiveBannerController(AdminBannerRepository bannerRepository) {
        this.bannerRepository = bannerRepository;
    }

    @GetMapping("/active")
    public List<UserManagementService.BannerSummary> listActive(@AuthenticationPrincipal AuthenticatedUser actor) {
        return bannerRepository.findByOrganization_IdAndActiveTrueOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(UserManagementService.BannerSummary::from)
                .toList();
    }
}
