package com.manacommunity.homeservices.legacy.dailyhelp.repository;

import com.manacommunity.homeservices.legacy.dailyhelp.entity.GlobalStaffProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GlobalStaffProfileRepository extends JpaRepository<GlobalStaffProfile, Long> {
    Optional<GlobalStaffProfile> findByStaffUuid(String staffUuid);
    Optional<GlobalStaffProfile> findByPhoneHash(String phoneHash);
}
