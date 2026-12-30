package com.placement.tracker.service.impl;

import com.placement.tracker.dto.response.SystemSettingResponse;
import com.placement.tracker.entity.SystemSetting;
import com.placement.tracker.entity.User;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.SystemSettingRepository;
import com.placement.tracker.repository.UserRepository;
import com.placement.tracker.request.UpdateSystemSettingRequest;
import com.placement.tracker.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SystemSettingServiceImpl implements SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable("systemSettings")
    public List<SystemSettingResponse> getAllSettings() {
        return settingRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @CacheEvict(value = "systemSettings", allEntries = true)
    public SystemSettingResponse updateSetting(String key, UpdateSystemSettingRequest request, Long adminUserId) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElse(SystemSetting.builder().settingKey(key).build());

        setting.setSettingValue(request.getSettingValue().trim());
        if (request.getDescription() != null) {
            setting.setDescription(request.getDescription());
        }
        setting.setUpdatedBy(admin);
        return toResponse(settingRepository.save(setting));
    }

    @Override
    @Transactional(readOnly = true)
    public String getValue(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(defaultValue);
    }

    @Override
    @Transactional(readOnly = true)
    public int getIntValue(String key, int defaultValue) {
        String val = getValue(key, null);
        if (val == null) return defaultValue;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public double getDoubleValue(String key, double defaultValue) {
        String val = getValue(key, null);
        if (val == null) return defaultValue;
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean getBooleanValue(String key, boolean defaultValue) {
        String val = getValue(key, null);
        if (val == null) return defaultValue;
        return Boolean.parseBoolean(val.trim());
    }

    private SystemSettingResponse toResponse(SystemSetting s) {
        return SystemSettingResponse.builder()
                .id(s.getId())
                .settingKey(s.getSettingKey())
                .settingValue(s.getSettingValue())
                .description(s.getDescription())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
