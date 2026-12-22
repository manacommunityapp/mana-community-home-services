package com.manacommunity.homeservices.controller;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.homeservices.dto.BookServiceRequest;
import com.manacommunity.homeservices.dto.CompleteBookingRequest;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceBooking;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceCategory;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceProvider;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.HomeServiceMarketplaceService;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.service.LoggedInUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController("homeServiceMarketplaceController")
@RequestMapping("/api/home-services")
@RequiredArgsConstructor
public class HomeServiceMarketplaceController {

    private final HomeServiceMarketplaceService service;
    private final LoggedInUserService loggedInUserService;

    @GetMapping("/categories")
    public ResponseEntity<List<HomeServiceMarketplaceCategory>> getCategories() {
        return ResponseEntity.ok(service.getCategories());
    }

    @GetMapping("/providers")
    public ResponseEntity<List<HomeServiceMarketplaceProvider>> getProviders(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Long categoryId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(principal, user, communityId);
        return ResponseEntity.ok(service.getProviders(scoped, categoryId));
    }

    @GetMapping("/providers/{id}")
    public ResponseEntity<HomeServiceMarketplaceProvider> getProvider(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServiceMarketplaceProvider provider = service.getProviderById(id);
        HomeServicesTenantSupport.verifySameCommunity(principal, user, provider.getCommunityId(), "HomeServiceProvider");
        return ResponseEntity.ok(provider);
    }

    @PostMapping("/bookings")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> bookService(
            @RequestBody BookServiceRequest req,
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(principal, user, communityId);
        HomeServiceMarketplaceProvider provider = service.getProviderById(req.getProviderId());
        HomeServicesTenantSupport.verifySameCommunity(principal, user, provider.getCommunityId(), "HomeServiceProvider");
        HomeServiceMarketplaceBooking booking = service.bookService(
                scoped, user.getId(), req.getProviderId(),
                req.getScheduledDate(), req.getScheduledTime(),
                req.getDescription(), req.getFlatNo() != null ? req.getFlatNo() : user.getFlatNo());
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN')")
    public ResponseEntity<List<HomeServiceMarketplaceBooking>> getAllBookings(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(principal, user, communityId);
        return ResponseEntity.ok(service.getAllBookings(scoped, status));
    }

    @GetMapping("/bookings/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<HomeServiceMarketplaceBooking>> getMyBookings(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(principal, user, communityId);
        return ResponseEntity.ok(service.getResidentBookings(scoped, user.getId()));
    }

    @PutMapping("/bookings/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN','VENDOR','PROVIDER')")
    public ResponseEntity<HomeServiceMarketplaceBooking> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServiceMarketplaceBooking existing = service.getBookingById(id);
        HomeServicesTenantSupport.verifySameCommunity(principal, user, existing.getCommunityId(), "Booking");
        return ResponseEntity.ok(service.updateBookingStatus(id, body.get("status")));
    }

    @PostMapping("/bookings/{id}/complete")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> completeBooking(
            @PathVariable Long id,
            @RequestBody CompleteBookingRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServiceMarketplaceBooking existing = service.getBookingById(id);
        HomeServicesTenantSupport.verifySameCommunity(principal, user, existing.getCommunityId(), "Booking");
        if (!HomeServicesTenantSupport.isAdmin(principal, user)
                && (existing.getResidentUserId() == null || !existing.getResidentUserId().equals(user.getId()))) {
            throw new UnauthorizedActionException("Access denied: you may only complete your own booking");
        }
        return ResponseEntity.ok(service.completeBookingWithRating(
                id, user.getId(), req.getRating(), req.getReview(), req.getAmount()));
    }

    @PutMapping("/bookings/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> cancelBooking(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServiceMarketplaceBooking existing = service.getBookingById(id);
        HomeServicesTenantSupport.verifySameCommunity(principal, user, existing.getCommunityId(), "Booking");
        if (!HomeServicesTenantSupport.isAdmin(principal, user)
                && (existing.getResidentUserId() == null || !existing.getResidentUserId().equals(user.getId()))) {
            throw new UnauthorizedActionException("Access denied: you may only cancel your own booking");
        }
        return ResponseEntity.ok(service.cancelBooking(id, body.get("reason")));
    }
}
