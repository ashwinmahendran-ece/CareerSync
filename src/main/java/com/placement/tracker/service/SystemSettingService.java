package com.placement.tracker.service;

import com.placement.tracker.dto.response.SystemSettingResponse;
import com.placement.tracker.request.UpdateSystemSettingRequest;

import java.util.List;

public interface SystemSettingService {
    List<SystemSettingResponse> getAllSettings();
    SystemSettingResponse updateSetting(String key, UpdateSystemSettingRequest request, Long adminUserId);
    String getValue(String key, String defaultValue);
    int getIntValue(String key, int defaultValue);
    double getDoubleValue(String key, double defaultValue);
    boolean getBooleanValue(String key, boolean defaultValue);
}
