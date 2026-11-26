package com.manacommunity.homeservices.service;

import com.manacommunity.homeservices.dto.DomesticStaffRequest;
import com.manacommunity.homeservices.dto.DomesticStaffResponse;
import com.manacommunity.homeservices.model.DomesticStaff;

import java.util.List;

public interface DomesticStaffService {

    List<DomesticStaffResponse> getStaff(Long communityId, DomesticStaff.StaffRole role);

    DomesticStaffResponse getStaffById(Long id);

    DomesticStaffResponse createStaff(Long communityId, DomesticStaffRequest request);

    DomesticStaffResponse updateStaff(Long id, DomesticStaffRequest request);

    void removeStaff(Long id);
}
