package com.manacommunity.homeservices.service;

import com.manacommunity.homeservices.dto.StaffJobPostRequest;
import com.manacommunity.homeservices.dto.StaffJobPostResponse;
import com.manacommunity.common.user.model.AppUser;

import java.util.List;

public interface StaffJobPostService {

    List<StaffJobPostResponse> getJobPosts(Long communityId);

    StaffJobPostResponse createJobPost(StaffJobPostRequest request, AppUser user);

    StaffJobPostResponse closeJobPost(Long id);
}
