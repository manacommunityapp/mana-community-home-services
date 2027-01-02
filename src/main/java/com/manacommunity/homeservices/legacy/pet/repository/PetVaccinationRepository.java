package com.manacommunity.homeservices.legacy.pet.repository;

import com.manacommunity.homeservices.legacy.pet.entity.PetVaccination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetVaccinationRepository extends JpaRepository<PetVaccination, Long> {

    List<PetVaccination> findByPetIdOrderByGivenOnDesc(Long petId);

    List<PetVaccination> findByCommunityId(Long communityId);
}
