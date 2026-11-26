package com.manacommunity.homeservices.repository;

import com.manacommunity.homeservices.entity.HomeServiceMarketplaceBooking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeServiceMarketplaceBookingRepository extends JpaRepository<HomeServiceMarketplaceBooking, Long> {
    List<HomeServiceMarketplaceBooking> findByCommunityIdAndResidentUserId(Long communityId, Long residentUserId);
    List<HomeServiceMarketplaceBooking> findByCommunityId(Long communityId);
    List<HomeServiceMarketplaceBooking> findByCommunityIdAndStatus(Long communityId, String status);
}
