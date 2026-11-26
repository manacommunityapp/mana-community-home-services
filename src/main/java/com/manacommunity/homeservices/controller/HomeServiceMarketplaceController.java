package com.manacommunity.homeservices.controller;

import com.manacommunity.homeservices.dto.BookServiceRequest;
import com.manacommunity.homeservices.dto.CompleteBookingRequest;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceBooking;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceCategory;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceProvider;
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
            @RequestParam Long communityId,
            @RequestParam(required = false) Long categoryId) {
        return ResponseEntity.ok(service.getProviders(communityId, categoryId));
    }

    @GetMapping("/providers/{id}")
    public ResponseEntity<HomeServiceMarketplaceProvider> getProvider(@PathVariable Long id) {
        return ResponseEntity.ok(service.getProviderById(id));
    }

    @PostMapping("/bookings")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> bookService(
            @RequestBody BookServiceRequest req,
            @RequestParam Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServiceMarketplaceBooking booking = service.bookService(
                communityId, user.getId(), req.getProviderId(),
                req.getScheduledDate(), req.getScheduledTime(),
                req.getDescription(), req.getFlatNo() != null ? req.getFlatNo() : user.getFlatNo());
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/bookings")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<HomeServiceMarketplaceBooking>> getAllBookings(
            @RequestParam Long communityId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(service.getAllBookings(communityId, status));
    }

    @GetMapping("/bookings/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<HomeServiceMarketplaceBooking>> getMyBookings(
            @RequestParam Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        return ResponseEntity.ok(service.getResidentBookings(communityId, user.getId()));
    }

    @PutMapping("/bookings/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(service.updateBookingStatus(id, body.get("status")));
    }

    @PostMapping("/bookings/{id}/complete")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> completeBooking(
            @PathVariable Long id,
            @RequestBody CompleteBookingRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        return ResponseEntity.ok(service.completeBookingWithRating(
                id, user.getId(), req.getRating(), req.getReview(), req.getAmount()));
    }

    @PutMapping("/bookings/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HomeServiceMarketplaceBooking> cancelBooking(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(service.cancelBooking(id, body.get("reason")));
    }
}
