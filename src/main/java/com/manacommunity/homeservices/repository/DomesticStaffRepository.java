package com.manacommunity.homeservices.repository;

import com.manacommunity.homeservices.model.DomesticStaff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DomesticStaffRepository extends JpaRepository<DomesticStaff, Long> {

    List<DomesticStaff> findByCommunityIdOrderByNameAsc(Long communityId);

    List<DomesticStaff> findByCommunityIdAndRoleOrderByNameAsc(Long communityId, DomesticStaff.StaffRole role);
}
