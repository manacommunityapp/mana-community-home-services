package com.manacommunity.homeservices.legacy.dailyhelp.ranking;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.LoggedInUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController("legacyDomesticHelpRankingController")
@RequestMapping("/api/dailyhelp/recommendations")
@RequiredArgsConstructor
public class DomesticHelpRankingController {

    private final DomesticHelpRankingService rankingService;
    private final LoggedInUserService loggedInUserService;

    @PostMapping("/search")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DomesticHelpRecommendationResponse> searchDomesticHelp(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DomesticHelpRankingRequest request) {
        HomeServicesTenantSupport.resolveCommunityId(principal, loggedInUserService.resolve(principal), request.communityId());
        return ResponseEntity.ok(rankingService.rankDomesticHelp(request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DomesticHelpRecommendationResponse> getRecommendations(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam Long communityId,
            @RequestParam(defaultValue = "COOK") String category,
            @RequestParam(required = false, defaultValue = "") String tower,
            @RequestParam(required = false, defaultValue = "20") Integer limit) {
        HomeServicesTenantSupport.resolveCommunityId(principal, loggedInUserService.resolve(principal), communityId);
        DomesticHelpRankingRequest request = DomesticHelpRankingRequest.builder()
                .communityId(communityId)
                .category(category)
                .residentTower(tower)
                .limit(limit)
                .build();
        return ResponseEntity.ok(rankingService.rankDomesticHelp(request));
    }
}
