package com.manacommunity.homeservices.legacy.dailyhelp.repository;

import com.manacommunity.homeservices.legacy.dailyhelp.entity.FlatStaffContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FlatStaffContractRepository extends JpaRepository<FlatStaffContract, Long> {
    List<FlatStaffContract> findByCommunityIdAndFlatIdAndIsActiveTrue(Long communityId, Long flatId);
    List<FlatStaffContract> findByAffiliation_IdAndIsActiveTrue(Long affiliationId);
    List<FlatStaffContract> findByCommunityIdAndAffiliation_StaffProfile_StaffUuidAndIsActiveTrue(
            Long communityId, String staffUuid);
    List<FlatStaffContract> findByCommunityIdAndResident_IdAndIsActiveTrue(Long communityId, Long residentId);
}
