package com.placement.tracker.service;

import com.placement.tracker.dto.response.InterviewScheduleResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.request.InterviewScheduleRequest;
import com.placement.tracker.request.UpdateInterviewRequest;

import java.util.List;

public interface InterviewScheduleService {
    InterviewScheduleResponse scheduleInterview(InterviewScheduleRequest request, Long adminUserId);
    InterviewScheduleResponse updateInterview(Long interviewId, UpdateInterviewRequest request, Long adminUserId);
    List<InterviewScheduleResponse> getMyInterviews(Long studentUserId);
    List<InterviewScheduleResponse> getInterviewsForApplication(Long applicationId, Long requesterUserId, boolean isAdmin);
    PagedResponse<InterviewScheduleResponse> getInterviewsByDrive(Long driveId, int page, int size);
}
