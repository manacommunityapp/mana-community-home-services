package com.manacommunity.homeservices.legacy.pet.service;

import com.manacommunity.common.exception.InvalidInputException;
import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.legacy.pet.entity.PetVaccination;
import com.manacommunity.homeservices.legacy.pet.repository.PetVaccinationRepository;
import com.manacommunity.homeservices.model.entity.PetEntity;
import com.manacommunity.homeservices.repository.PetRepository;
import com.manacommunity.homeservices.security.HomeServicesTenantSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service("legacyPetHealthService")
@RequiredArgsConstructor
public class PetHealthService {

    static final int REMIND_DAYS_AHEAD = 14;
    static final int REMIND_AGAIN_AFTER_DAYS = 7;
    static final int DUE_SOON_DAYS = 30;

    private final PetRepository pets;
    private final PetVaccinationRepository vaccinations;

    public record Input(String vaccineName, String givenOn, String nextDueOn, String vetName, String certificateUrl) {
    }

    public record PetStatus(Long petId, String petName, String species, String ownerName, String ownerFlat,
                            LocalDate vaccineExpiryDate, String state) {
    }

    public record Overview(int totalPets, int upToDate, int dueSoon, int overdue, int noRecord, List<PetStatus> needingAttention) {
    }

    @Transactional(readOnly = true)
    public List<PetVaccination> history(UserPrincipal principal, AppUser user, Long petId) {
        PetEntity pet = visible(principal, user, petId);
        return vaccinations.findByPetIdOrderByGivenOnDesc(pet.getId());
    }

    @Transactional
    public PetVaccination add(UserPrincipal principal, AppUser user, Long petId, Input input, LocalDate today) {
        PetEntity pet = visible(principal, user, petId);
        if (input.vaccineName() == null || input.vaccineName().isBlank()) {
            throw new InvalidInputException("Say which vaccine was given.");
        }
        LocalDate given = date(input.givenOn(), "given");
        if (given.isAfter(today)) {
            throw new InvalidInputException("The vaccination date cannot be in the future.");
        }
        LocalDate next = input.nextDueOn() == null || input.nextDueOn().isBlank() ? null : date(input.nextDueOn(), "next due");
        if (next != null && !next.isAfter(given)) {
            throw new InvalidInputException("The next dose must be due after this one was given.");
        }
        String certificate = input.certificateUrl() == null || input.certificateUrl().isBlank() ? null : input.certificateUrl().trim();
        if (certificate != null && (!(certificate.startsWith("https://") || certificate.startsWith("/")) || certificate.contains(" "))) {
            throw new InvalidInputException("The certificate must be an uploaded file.");
        }
        String recordedBy = user != null ? user.getFullName() : (principal != null ? principal.getUsername() : "system");
        PetVaccination saved = vaccinations.save(PetVaccination.builder()
                .petId(pet.getId())
                .communityId(pet.getCommunityId())
                .vaccineName(input.vaccineName().trim())
                .givenOn(given)
                .nextDueOn(next)
                .vetName(blank(input.vetName()))
                .certificateUrl(certificate)
                .recordedBy(recordedBy)
                .createdAt(LocalDateTime.now())
                .build());
        refresh(pet);
        return saved;
    }

    @Transactional
    public void delete(UserPrincipal principal, AppUser user, Long petId, Long vaccinationId) {
        PetEntity pet = visible(principal, user, petId);
        PetVaccination record = vaccinations.findById(vaccinationId)
                .filter(v -> v.getPetId().equals(pet.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("PetVaccination", vaccinationId));
        vaccinations.delete(record);
        refresh(pet);
    }

    void refresh(PetEntity pet) {
        List<PetVaccination> all = vaccinations.findByPetIdOrderByGivenOnDesc(pet.getId());
        pet.setIsVaccinated(!all.isEmpty());
        pet.setVaccineExpiryDate(soonestDue(all));
        pet.setLastVaccineReminderOn(null);
        pets.save(pet);
    }

    static LocalDate soonestDue(List<PetVaccination> all) {
        Map<String, PetVaccination> latest = new HashMap<>();
        for (PetVaccination v : all) {
            latest.merge(v.getVaccineName().toLowerCase(Locale.ROOT), v, (a, b) -> a.getGivenOn().isBefore(b.getGivenOn()) ? b : a);
        }
        return latest.values().stream().map(PetVaccination::getNextDueOn).filter(d -> d != null).min(Comparator.naturalOrder()).orElse(null);
    }

    static String stateOf(PetEntity pet, LocalDate today) {
        if (pet.getVaccineExpiryDate() == null) {
            return Boolean.TRUE.equals(pet.getIsVaccinated()) ? "UP_TO_DATE" : "NO_RECORD";
        }
        if (pet.getVaccineExpiryDate().isBefore(today)) {
            return "OVERDUE";
        }
        return pet.getVaccineExpiryDate().isAfter(today.plusDays(DUE_SOON_DAYS)) ? "UP_TO_DATE" : "DUE_SOON";
    }

    @Transactional(readOnly = true)
    public Overview overview(UserPrincipal principal, AppUser staff, LocalDate today) {
        if (!HomeServicesTenantSupport.isAdmin(principal, staff)) {
            throw new UnauthorizedActionException("Community staff access required");
        }
        Long communityId = HomeServicesTenantSupport.resolveCommunityId(principal, staff, null);
        int upToDate = 0;
        int dueSoon = 0;
        int overdue = 0;
        int none = 0;
        List<PetStatus> attention = new ArrayList<>();
        List<PetEntity> active = pets.findByCommunityIdAndStatusOrderByIdDesc(communityId, "ACTIVE");
        for (PetEntity pet : active) {
            String state = stateOf(pet, today);
            switch (state) {
                case "UP_TO_DATE" -> upToDate++;
                case "DUE_SOON" -> dueSoon++;
                case "OVERDUE" -> overdue++;
                default -> none++;
            }
            if (!state.equals("UP_TO_DATE")) {
                attention.add(new PetStatus(
                        pet.getId(),
                        pet.getName(),
                        pet.getSpecies(),
                        pet.getOwnerName(),
                        pet.getFlatNumber(),
                        pet.getVaccineExpiryDate(),
                        state));
            }
        }
        attention.sort(Comparator.comparing((PetStatus s) -> switch (s.state()) {
            case "OVERDUE" -> 0;
            case "DUE_SOON" -> 1;
            default -> 2;
        }).thenComparing(s -> s.vaccineExpiryDate() == null ? LocalDate.MAX : s.vaccineExpiryDate()));
        return new Overview(active.size(), upToDate, dueSoon, overdue, none, attention);
    }

    @Scheduled(cron = "${app.pets.vaccine-reminder-cron:0 0 9 * * *}")
    public void remindDaily() {
        remind(LocalDate.now());
    }

    @Transactional
    public int remind(LocalDate today) {
        int sent = 0;
        for (PetEntity pet : pets.findByStatusAndVaccineExpiryDateLessThanEqual("ACTIVE", today.plusDays(REMIND_DAYS_AHEAD))) {
            if (pet.getOwnerId() == null || (pet.getLastVaccineReminderOn() != null
                    && pet.getLastVaccineReminderOn().isAfter(today.minusDays(REMIND_AGAIN_AFTER_DAYS)))) {
                continue;
            }
            pet.setLastVaccineReminderOn(today);
            pets.save(pet);
            log.info("Pet vaccination reminder flagged for pet {} (ownerId={}, due={})",
                    pet.getId(), pet.getOwnerId(), pet.getVaccineExpiryDate());
            sent++;
        }
        return sent;
    }

    private PetEntity visible(UserPrincipal principal, AppUser user, Long petId) {
        PetEntity pet = pets.findById(petId).orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        Long userId = user != null ? user.getId() : (principal != null ? principal.getId() : null);
        boolean owner = userId != null && userId.equals(pet.getOwnerId());
        Long userCommunityId = (user != null && user.getCommunity() != null) ? user.getCommunity().getId()
                : (principal != null ? principal.getCommunityId() : null);
        boolean sameSocietyStaff = HomeServicesTenantSupport.isAdmin(principal, user)
                && userCommunityId != null
                && userCommunityId.equals(pet.getCommunityId());
        if (!owner && !sameSocietyStaff && !HomeServicesTenantSupport.isSuperAdmin(principal, user)) {
            throw new ResourceNotFoundException("Pet", petId);
        }
        return pet;
    }

    private static LocalDate date(String value, String what) {
        try {
            return LocalDate.parse(value == null ? "" : value.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new InvalidInputException("Give the " + what + " date as yyyy-mm-dd.");
        }
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
