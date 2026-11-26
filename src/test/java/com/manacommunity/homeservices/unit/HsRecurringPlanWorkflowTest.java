package com.manacommunity.homeservices.unit;

import com.manacommunity.homeservices.entity.HsRecurringPlan;
import com.manacommunity.homeservices.repository.HsRecurringPlanRepository;
import com.manacommunity.homeservices.service.HsBookingService;
import com.manacommunity.homeservices.service.HsRecurringPlanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Home Services Recurring Plans & Subscription Workflow Tests")
class HsRecurringPlanWorkflowTest {

    @Mock
    private HsRecurringPlanRepository planRepo;

    @Mock
    private HsBookingService bookingService;

    @InjectMocks
    private HsRecurringPlanService planService;

    private HsRecurringPlan samplePlan;

    @BeforeEach
    void setUp() {
        samplePlan = HsRecurringPlan.builder()
                .id(1L)
                .communityId(10L)
                .userId(100L)
                .category("CLEANING")
                .frequency("WEEKLY")
                .nextServiceDate(LocalDate.now().plusDays(7))
                .preferredTime(LocalTime.of(10, 0))
                .status("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("Retrieve recurring plans for user")
    void testMyPlans() {
        when(planRepo.findByUserId(100L)).thenReturn(List.of(samplePlan));

        List<HsRecurringPlan> result = planService.myPlans(100L);
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("CLEANING", result.get(0).getCategory());
        verify(planRepo).findByUserId(100L);
    }

    @Test
    @DisplayName("Create new recurring plan successfully")
    void testCreatePlan() {
        when(planRepo.save(any(HsRecurringPlan.class))).thenReturn(samplePlan);

        HsRecurringPlan created = planService.create(samplePlan);
        assertNotNull(created);
        assertEquals(1L, created.getId());
        assertEquals("ACTIVE", created.getStatus());
        verify(planRepo).save(samplePlan);
    }

    @Test
    @DisplayName("Pause recurring plan updates status to PAUSED")
    void testPausePlan() {
        when(planRepo.findById(1L)).thenReturn(Optional.of(samplePlan));
        when(planRepo.save(any(HsRecurringPlan.class))).thenAnswer(i -> i.getArgument(0));

        HsRecurringPlan paused = planService.pause(1L);
        assertNotNull(paused);
        assertEquals("PAUSED", paused.getStatus());
        assertNotNull(paused.getUpdatedAt());
        verify(planRepo).save(samplePlan);
    }

    @Test
    @DisplayName("Cancel recurring plan updates status to CANCELLED")
    void testCancelPlan() {
        when(planRepo.findById(1L)).thenReturn(Optional.of(samplePlan));
        when(planRepo.save(any(HsRecurringPlan.class))).thenAnswer(i -> i.getArgument(0));

        HsRecurringPlan cancelled = planService.cancel(1L);
        assertNotNull(cancelled);
        assertEquals("CANCELLED", cancelled.getStatus());
        assertNotNull(cancelled.getUpdatedAt());
        verify(planRepo).save(samplePlan);
    }
}
