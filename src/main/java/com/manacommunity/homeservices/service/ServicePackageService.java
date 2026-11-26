package com.manacommunity.homeservices.service;

import com.manacommunity.homeservices.dto.ServicePackageRequest;
import com.manacommunity.homeservices.dto.ServicePackageResponse;
import com.manacommunity.common.user.model.AppUser;

import java.util.List;

public interface ServicePackageService {

    List<ServicePackageResponse> getPackages(AppUser user);

    ServicePackageResponse createPackage(ServicePackageRequest request, AppUser user);

    ServicePackageResponse markPaid(Long packageId);
}
