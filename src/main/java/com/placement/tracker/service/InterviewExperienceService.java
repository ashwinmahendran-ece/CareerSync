package com.placement.tracker.service;

import com.placement.tracker.request.CreateInterviewExperienceRequest;
import com.placement.tracker.dto.response.InterviewExperienceResponse;
import com.placement.tracker.dto.response.PagedResponse;

public interface InterviewExperienceService {
    InterviewExperienceResponse submit(Long studentUserId, CreateInterviewExperienceRequest request);
    PagedResponse<InterviewExperienceResponse> getApproved(int page, int size);
    PagedResponse<InterviewExperienceResponse> getPending(int page, int size);
    PagedResponse<InterviewExperienceResponse> getByCompany(Long companyId, int page, int size);
    PagedResponse<InterviewExperienceResponse> getByStudent(Long studentId, int page, int size);
    InterviewExperienceResponse approve(Long id);
    void delete(Long id);
    InterviewExperienceResponse upvote(Long id);
}
