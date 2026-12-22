package com.manacommunity.homeservices.controller;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.dto.HomeServiceReportRequest;
import com.manacommunity.homeservices.model.entity.HomeServiceReportEntity;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.HomeServiceReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController("homeServiceReportController")
@RequestMapping("/api/v1/home-services/reports")
@RequiredArgsConstructor
public class HomeServiceReportController {
    private final HomeServiceReportService reportService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceReportEntity> createReport(
            @RequestBody HomeServiceReportRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        return ResponseEntity.ok(reportService.createReport(req));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN')")
    public ResponseEntity<List<HomeServiceReportEntity>> getReports(
            @RequestParam(required = false) String communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long callerComm = HomeServicesTenantSupport.resolveCommunityId(
                principal, principal != null ? principal.getAppUser() : null, null);
        String resolved = String.valueOf(callerComm);
        if (communityId != null && !communityId.isBlank()) {
            if (!HomeServicesTenantSupport.isSuperAdmin(principal, null) && !communityId.equals(resolved)) {
                throw new UnauthorizedActionException("Access denied: cross-community reports rejected");
            }
            resolved = communityId;
        }
        return ResponseEntity.ok(reportService.getCommunityReports(resolved));
    }
}
