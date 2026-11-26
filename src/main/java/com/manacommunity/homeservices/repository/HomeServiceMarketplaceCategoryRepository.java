package com.manacommunity.homeservices.repository;

import com.manacommunity.homeservices.entity.HomeServiceMarketplaceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeServiceMarketplaceCategoryRepository extends JpaRepository<HomeServiceMarketplaceCategory, Long> {
    List<HomeServiceMarketplaceCategory> findByIsActiveTrue();
}
