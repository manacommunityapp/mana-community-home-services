package com.manacommunity.homeservices.legacy.pet.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.legacy.pet.entity.PetVaccination;
import com.manacommunity.homeservices.legacy.pet.service.PetHealthService;
import com.manacommunity.homeservices.service.LoggedInUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController("legacyPetHealthController")
@RequestMapping({"/api/pets", "/pets"})
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class PetHealthController {

    private final PetHealthService service;
    private final LoggedInUserService loggedInUserService;

    @GetMapping("/{id}/vaccinations")
    public List<PetVaccination> history(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return service.history(principal, loggedInUserService.resolve(principal), id);
    }

    @PostMapping("/{id}/vaccinations")
    public ResponseEntity<PetVaccination> add(@PathVariable Long id, @RequestBody PetHealthService.Input input,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.add(principal, loggedInUserService.resolve(principal), id, input, LocalDate.now()));
    }

    @DeleteMapping("/{id}/vaccinations/{vaccinationId}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @PathVariable Long vaccinationId,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        service.delete(principal, loggedInUserService.resolve(principal), id, vaccinationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/vaccination-overview")
    public PetHealthService.Overview overview(@AuthenticationPrincipal UserPrincipal principal) {
        return service.overview(principal, loggedInUserService.resolve(principal), LocalDate.now());
    }
}
