package com.manacommunity.homeservices.service;

import com.manacommunity.homeservices.entity.HomeServiceMarketplaceBooking;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceCategory;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceProvider;
import com.manacommunity.homeservices.repository.HomeServiceMarketplaceBookingRepository;
import com.manacommunity.homeservices.repository.HomeServiceMarketplaceCategoryRepository;
import com.manacommunity.homeservices.repository.HomeServiceMarketplaceProviderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeServiceMarketplaceService {

    private final HomeServiceMarketplaceCategoryRepository categoryRepository;
    private final HomeServiceMarketplaceProviderRepository providerRepository;
    private final HomeServiceMarketplaceBookingRepository bookingRepository;

    public List<HomeServiceMarketplaceCategory> getCategories() {
        return categoryRepository.findByIsActiveTrue();
    }

    public List<HomeServiceMarketplaceProvider> getProviders(Long communityId, Long categoryId) {
        if (categoryId != null) {
            return providerRepository.findByCommunityIdAndCategoryIdAndIsAvailableTrue(communityId, categoryId);
        }
        return providerRepository.findByCommunityId(communityId);
    }

    public List<HomeServiceMarketplaceProvider> getProvidersByCategory(Long communityId, Long categoryId) {
        return providerRepository.findByCommunityIdAndCategoryIdAndIsAvailableTrue(communityId, categoryId);
    }

    public HomeServiceMarketplaceProvider getProviderById(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Provider not found: " + id));
    }

    public HomeServiceMarketplaceBooking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found: " + id));
    }

    @Transactional
    public HomeServiceMarketplaceBooking bookService(Long communityId, Long residentUserId, Long providerId,
                                          LocalDate date, LocalTime time, String description, String flatNo) {
        HomeServiceMarketplaceProvider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new RuntimeException("Provider not found: " + providerId));

        HomeServiceMarketplaceBooking booking = HomeServiceMarketplaceBooking.builder()
                .communityId(communityId)
                .residentUserId(residentUserId)
                .provider(provider)
                .flatNo(flatNo)
                .scheduledDate(date)
                .scheduledTime(time)
                .description(description)
                .status("REQUESTED")
                .paymentStatus("PENDING")
                .build();

        return bookingRepository.save(booking);
    }

    @Transactional
    public HomeServiceMarketplaceBooking updateBookingStatus(Long bookingId, String status) {
        HomeServiceMarketplaceBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found: " + bookingId));
        booking.setStatus(status);
        booking.setUpdatedAt(LocalDateTime.now());
        if ("COMPLETED".equals(status)) {
            booking.setCompletedAt(LocalDateTime.now());
        }
        return bookingRepository.save(booking);
    }

    @Transactional
    public HomeServiceMarketplaceBooking completeBookingWithRating(Long bookingId, Long residentUserId,
                                                        Integer rating, String review, BigDecimal amount) {
        HomeServiceMarketplaceBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found: " + bookingId));

        booking.setStatus("COMPLETED");
        booking.setResidentRating(rating);
        booking.setResidentReview(review);
        booking.setAmount(amount);
        booking.setCompletedAt(LocalDateTime.now());
        booking.setUpdatedAt(LocalDateTime.now());

        // Update provider rolling average
        HomeServiceMarketplaceProvider provider = booking.getProvider();
        int oldCount = provider.getRatingCount();
        BigDecimal oldRating = provider.getRating();
        BigDecimal newRating = oldRating.multiply(BigDecimal.valueOf(oldCount))
                .add(BigDecimal.valueOf(rating))
                .divide(BigDecimal.valueOf(oldCount + 1), 2, RoundingMode.HALF_UP);
        provider.setRating(newRating);
        provider.setRatingCount(oldCount + 1);
        provider.setUpdatedAt(LocalDateTime.now());
        providerRepository.save(provider);

        return bookingRepository.save(booking);
    }

    @Transactional
    public HomeServiceMarketplaceBooking cancelBooking(Long bookingId, String reason) {
        HomeServiceMarketplaceBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found: " + bookingId));
        booking.setStatus("CANCELLED");
        booking.setCancelledReason(reason);
        booking.setUpdatedAt(LocalDateTime.now());
        return bookingRepository.save(booking);
    }

    public List<HomeServiceMarketplaceBooking> getResidentBookings(Long communityId, Long residentUserId) {
        return bookingRepository.findByCommunityIdAndResidentUserId(communityId, residentUserId);
    }

    public List<HomeServiceMarketplaceBooking> getAllBookings(Long communityId, String status) {
        if (status != null && !status.isBlank()) {
            return bookingRepository.findByCommunityIdAndStatus(communityId, status);
        }
        return bookingRepository.findByCommunityId(communityId);
    }
}
