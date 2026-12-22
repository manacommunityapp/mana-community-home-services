package com.manacommunity.homeservices.controller;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.dto.HomeServiceBidRequest;
import com.manacommunity.homeservices.dto.HomeServiceRequirementRequest;
import com.manacommunity.homeservices.model.entity.HomeServiceRequirementEntity;
import com.manacommunity.homeservices.model.entity.RequirementWorkerResponseEntity;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.HomeServiceRequirementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController("homeServiceRequirementController")
@RequestMapping("/api/v1/home-services/requirements")
@RequiredArgsConstructor
public class HomeServiceRequirementController {
    private final HomeServiceRequirementService requirementService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceRequirementEntity> createRequirement(
            @RequestBody HomeServiceRequirementRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        return ResponseEntity.ok(requirementService.createRequirement(req));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<HomeServiceRequirementEntity>> getRequirements(
            @RequestParam(required = false) String communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long callerComm = HomeServicesTenantSupport.resolveCommunityId(
                principal, principal != null ? principal.getAppUser() : null, null);
        String resolved = String.valueOf(callerComm);
        if (communityId != null && !communityId.isBlank()) {
            if (!HomeServicesTenantSupport.isSuperAdmin(principal, null) && !communityId.equals(resolved)) {
                throw new UnauthorizedActionException("Access denied: cross-community requirements rejected");
            }
            resolved = communityId;
        }
        return ResponseEntity.ok(requirementService.getCommunityRequirements(resolved));
    }

    @PostMapping("/{id}/bids")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RequirementWorkerResponseEntity> submitBid(
            @PathVariable String id,
            @RequestBody HomeServiceBidRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        req.setRequestId(id);
        return ResponseEntity.ok(requirementService.submitBid(req));
    }

    @GetMapping("/{id}/bids")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<RequirementWorkerResponseEntity>> getBids(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        return ResponseEntity.ok(requirementService.getBidsForRequirement(id));
    }
}
