package com.manacommunity.homeservices.repository;

import com.manacommunity.homeservices.entity.HomeServiceMarketplaceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeServiceMarketplaceProviderRepository extends JpaRepository<HomeServiceMarketplaceProvider, Long> {
    List<HomeServiceMarketplaceProvider> findByCommunityIdAndCategoryIdAndIsAvailableTrue(Long communityId, Long categoryId);
    List<HomeServiceMarketplaceProvider> findByCommunityId(Long communityId);
}
