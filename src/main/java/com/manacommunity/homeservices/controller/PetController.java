package com.manacommunity.homeservices.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.dto.*;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import com.manacommunity.homeservices.service.PetRegistryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/pets", "/api/pets"})
@RequiredArgsConstructor
public class PetController {

    private final PetRegistryService petRegistryService;

    /**
     * GET /pets
     * Community pet directory
     */
    @GetMapping
    public ResponseEntity<List<PetDto>> getPets(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String search,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(
                principal, principal != null ? principal.getAppUser() : null, communityId);
        log.info("Fetching pets list (communityId: {}, species: {}, search: {})", scoped, species, search);
        List<PetDto> pets = petRegistryService.getPets(scoped, species, search);
        return ResponseEntity.ok(pets);
    }

    /**
     * GET /pets/{id}
     * Get pet details by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<PetDto> getPetById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        PetDto dto = petRegistryService.getPetById(id);
        HomeServicesTenantSupport.verifySameCommunity(
                principal, principal != null ? principal.getAppUser() : null, dto.getCommunityId(), "Pet");
        return ResponseEntity.ok(dto);
    }

    /**
     * POST /pets
     * Register a pet
     */
    @PostMapping
    public ResponseEntity<PetDto> registerPet(
            @Valid @RequestBody PetRegistrationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long scoped = HomeServicesTenantSupport.resolveCommunityId(
                principal, principal != null ? principal.getAppUser() : null, request.getCommunityId());
        request.setCommunityId(scoped);
        request.setOwnerId(principal.getId());
        log.info("Incoming pet registration request for '{}'", request.getName());
        PetDto created = petRegistryService.registerPet(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * GET /pets/my
     * Get user's registered pets
     */
    @GetMapping({"/my", "/mine"})
    public ResponseEntity<List<PetDto>> getMyPets(@AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        return ResponseEntity.ok(petRegistryService.getMyPets(principal.getId()));
    }

    /**
     * GET /pets/services
     * Pet service providers (vets, walkers, groomers, trainers, sitters)
     */
    @GetMapping("/services")
    public ResponseEntity<List<PetServiceProviderDto>> getPetServices(
            @RequestParam(required = false) String type) {
        log.info("Fetching pet services (type: {})", type);
        List<PetServiceProviderDto> services = petRegistryService.getPetServices(type);
        return ResponseEntity.ok(services);
    }

    /**
     * GET /pets/services/{id}
     * Get specific pet service provider
     */
    @GetMapping("/services/{id}")
    public ResponseEntity<PetServiceProviderDto> getPetServiceById(@PathVariable Long id) {
        return ResponseEntity.ok(petRegistryService.getPetServiceById(id));
    }

    /**
     * POST /pets/services/{id}/book
     * Book a pet service
     */
    @PostMapping("/services/{id}/book")
    public ResponseEntity<PetBookingDto> bookPetService(
            @PathVariable Long id,
            @Valid @RequestBody PetBookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        log.info("Booking pet service with provider ID: {} for pet ID: {}", id, request.getPetId());
        PetBookingDto booking = petRegistryService.bookPetService(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    /**
     * GET /pets/bookings/my
     * Get resident's pet bookings
     */
    @GetMapping("/bookings/my")
    public ResponseEntity<List<PetBookingDto>> getMyBookings(@AuthenticationPrincipal UserPrincipal principal) {
        HomeServicesTenantSupport.resolveCommunityId(principal, principal != null ? principal.getAppUser() : null, null);
        return ResponseEntity.ok(petRegistryService.getMyBookings(principal.getId()));
    }
}
