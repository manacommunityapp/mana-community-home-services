package com.manacommunity.homeservices.unit;

import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.homeservices.instahelp.dto.InstaHelpRequest;
import com.manacommunity.homeservices.instahelp.dto.InstaHelpResponse;
import com.manacommunity.homeservices.instahelp.dto.RateRequest;
import com.manacommunity.homeservices.instahelp.model.InstaHelpBooking;
import com.manacommunity.homeservices.instahelp.repository.InstaHelpBookingRepository;
import com.manacommunity.homeservices.instahelp.service.impl.InstaHelpServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InstaHelp On-Demand Resident Booking Workflow Tests")
class InstaHelpWorkflowTest {

    @Mock
    private InstaHelpBookingRepository bookingRepository;

    @InjectMocks
    private InstaHelpServiceImpl instaHelpService;

    private InstaHelpBooking sampleBooking;
    private Community community;
    private AppUser resident;

    @BeforeEach
    void setUp() {
        community = new Community();
        community.setId(1L);

        resident = new AppUser();
        resident.setId(20L);

        sampleBooking = InstaHelpBooking.builder()
                .id(100L)
                .bookingRef("IH-20261126-001")
                .community(community)
                .resident(resident)
                .serviceType(InstaHelpBooking.ServiceType.CLEANING)
                .duration(InstaHelpBooking.Duration.ONE_HOUR)
                .status(InstaHelpBooking.BookingStatus.PENDING)
                .priceAmount(BigDecimal.valueOf(149))
                .helperName("Lakshmi B.")
                .helperEtaMinutes(15)
                .bookedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Create on-demand InstaHelp booking with automatic pricing and helper allocation")
    void testCreateBooking() {
        InstaHelpRequest request = new InstaHelpRequest();
        request.setServiceType("CLEANING");
        request.setDuration("ONE_HOUR");

        when(bookingRepository.save(any(InstaHelpBooking.class))).thenReturn(sampleBooking);

        InstaHelpResponse response = instaHelpService.create(1L, 20L, request);
        assertNotNull(response);
        assertEquals("IH-20261126-001", response.getBookingRef());
        assertEquals("CLEANING", response.getServiceType());
        assertEquals("Lakshmi B.", response.getHelperName());
        assertEquals(BigDecimal.valueOf(149), response.getPriceAmount());
        verify(bookingRepository).save(any(InstaHelpBooking.class));
    }

    @Test
    @DisplayName("Retrieve resident bookings")
    void testGetResidentBookings() {
        when(bookingRepository.findByResidentIdOrderByBookedAtDesc(20L))
                .thenReturn(List.of(sampleBooking));

        List<InstaHelpResponse> bookings = instaHelpService.getMyBookings(20L);
        assertNotNull(bookings);
        assertEquals(1, bookings.size());
        assertEquals("IH-20261126-001", bookings.get(0).getBookingRef());
        verify(bookingRepository).findByResidentIdOrderByBookedAtDesc(20L);
    }

    @Test
    @DisplayName("Cancel InstaHelp booking updates status to CANCELLED")
    void testCancelBooking() {
        when(bookingRepository.findByBookingRef("IH-20261126-001")).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(InstaHelpBooking.class))).thenAnswer(i -> i.getArgument(0));

        InstaHelpResponse response = instaHelpService.cancel("IH-20261126-001", 20L);
        assertNotNull(response);
        assertEquals("CANCELLED", response.getStatus());
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("Rate completed InstaHelp booking")
    void testRateBooking() {
        sampleBooking.setStatus(InstaHelpBooking.BookingStatus.COMPLETED);
        RateRequest rateRequest = new RateRequest();
        rateRequest.setRating(5);
        rateRequest.setFeedback("Excellent cleaning service");

        when(bookingRepository.findByBookingRef("IH-20261126-001")).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(InstaHelpBooking.class))).thenAnswer(i -> i.getArgument(0));

        InstaHelpResponse response = instaHelpService.rate("IH-20261126-001", 20L, rateRequest);
        assertNotNull(response);
        assertEquals(5, response.getResidentRating());
        assertEquals("Excellent cleaning service", response.getResidentFeedback());
        verify(bookingRepository).save(sampleBooking);
    }
}
