package com.manacommunity.homeservices.controller;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.dto.AdminAnalyticsDto;
import com.manacommunity.homeservices.model.entity.HomeServiceWorkerEntity;
import com.manacommunity.homeservices.model.enums.HomeServiceVerificationStatus;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.HomeServiceAdminService;
import com.manacommunity.homeservices.service.HomeServiceWorkerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController("homeServiceAdminController")
@RequestMapping("/api/v1/home-services/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN')")
public class HomeServiceAdminController {
    private final HomeServiceAdminService adminService;
    private final HomeServiceWorkerService workerService;

    @GetMapping("/analytics")
    public ResponseEntity<AdminAnalyticsDto> getAnalytics(
            @RequestParam(required = false) String communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long callerCommunityId = HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        String resolved = String.valueOf(callerCommunityId);
        if (communityId != null && !communityId.isBlank()) {
            if (!HomeServicesTenantSupport.isSuperAdmin(principal, null) && !communityId.equals(resolved)) {
                throw new UnauthorizedActionException("Access denied: cross-community analytics rejected");
            }
            resolved = communityId;
        }
        return ResponseEntity.ok(adminService.getAnalytics(resolved));
    }

    @PatchMapping("/workers/{workerId}/verify")
    public ResponseEntity<HomeServiceWorkerEntity> verifyWorker(
            @PathVariable String workerId,
            @RequestParam HomeServiceVerificationStatus status,
            @RequestParam(defaultValue = "true") boolean policeVerified,
            @RequestParam(defaultValue = "true") boolean communityVerified,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServiceWorkerEntity worker = workerService.updateVerification(workerId, status, policeVerified, communityVerified);
        if (worker.getCommunityId() != null && worker.getCommunityId().matches("\\d+")) {
            HomeServicesTenantSupport.verifySameCommunity(
                    principal, null, Long.parseLong(worker.getCommunityId()), "HomeServiceWorker");
        }
        return ResponseEntity.ok(worker);
    }
}
