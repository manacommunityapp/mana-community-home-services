package com.manacommunity.homeservices.legacy.dailyhelp.controller;

import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.legacy.dailyhelp.dto.DailyHelpDtos.*;
import com.manacommunity.homeservices.legacy.dailyhelp.service.DailyHelpAttendanceService;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.LoggedInUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController("legacyDailyHelpAttendanceController")
@RequestMapping("/api/daily-help")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN','ESTATE_MANAGER','FACILITY_MANAGER','FACILITY_ADMIN','GUARD','SECURITY','STAFF')")
@RequiredArgsConstructor
public class DailyHelpAttendanceController {

    private final DailyHelpAttendanceService attendanceService;
    private final LoggedInUserService loggedInUserService;

    @PostMapping("/workers/affiliate")
    public ResponseEntity<CrossSocietyStaffProfileDto> registerMultiSocietyWorker(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody MultiSocietyAffiliationRequest request) {
        AppUser user = loggedInUserService.resolve(principal);
        request.setCommunityId(HomeServicesTenantSupport.resolveCommunityId(principal, user, request.getCommunityId()));
        return ResponseEntity.ok(attendanceService.registerMultiSocietyWorker(request));
    }

    @GetMapping("/workers/{staffUuid}/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CrossSocietyStaffProfileDto> getCrossSocietyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String staffUuid) {
        HomeServicesTenantSupport.resolveCommunityId(principal, loggedInUserService.resolve(principal), null);
        return ResponseEntity.ok(attendanceService.getPublicCrossSocietyProfile(staffUuid));
    }

    @PostMapping("/gate/entry")
    public ResponseEntity<StaffGateScanResultDto> recordGateEntry(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody StaffGateScanRequest request) {
        AppUser user = loggedInUserService.resolve(principal);
        request.setCommunityId(HomeServicesTenantSupport.resolveCommunityId(principal, user, request.getCommunityId()));
        return ResponseEntity.ok(attendanceService.recordGateEntry(request));
    }

    @PostMapping("/gate/exit")
    public ResponseEntity<StaffGateScanResultDto> recordGateExit(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody StaffGateScanRequest request) {
        AppUser user = loggedInUserService.resolve(principal);
        request.setCommunityId(HomeServicesTenantSupport.resolveCommunityId(principal, user, request.getCommunityId()));
        return ResponseEntity.ok(attendanceService.recordGateExit(request));
    }

    @PostMapping("/attendance/reconcile")
    public ResponseEntity<List<FlatAttendanceReconciliationDto>> reconcileGateDwell(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody GateDwellIntervalDto dwell) {
        AppUser user = loggedInUserService.resolve(principal);
        dwell.setCommunityId(HomeServicesTenantSupport.resolveCommunityId(principal, user, dwell.getCommunityId()));
        return ResponseEntity.ok(attendanceService.reconcileGateDwellSession(dwell));
    }

    @GetMapping("/attendance/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FlatAttendanceReconciliationDto>> getFlatHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Long flatId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        AppUser user = loggedInUserService.resolve(principal);
        Long scopedCommunityId = HomeServicesTenantSupport.resolveCommunityId(principal, user, communityId);
        LocalDate resolvedEnd = endDate != null ? endDate : LocalDate.now();
        LocalDate resolvedStart = startDate != null ? startDate : resolvedEnd.minusDays(30);
        if (flatId != null) {
            return ResponseEntity.ok(attendanceService.getFlatAttendanceHistory(scopedCommunityId, flatId, resolvedStart, resolvedEnd));
        }
        Long uid = user != null ? user.getId() : (principal != null ? principal.getId() : null);
        return ResponseEntity.ok(attendanceService.getFlatAttendanceHistoryForUser(
                scopedCommunityId, uid, resolvedStart, resolvedEnd));
    }

    @PostMapping("/salary/settle")
    public ResponseEntity<MonthlySalarySettlementDto> settleMonthlySalary(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam Long contractId,
            @RequestParam String billingMonth) {
        AppUser user = loggedInUserService.resolve(principal);
        HomeServicesTenantSupport.verifySameCommunity(
                principal, user, attendanceService.resolveContractCommunityId(contractId), "FlatStaffContract");
        return ResponseEntity.ok(attendanceService.calculateMonthlySalarySettlement(contractId, billingMonth));
    }
}
