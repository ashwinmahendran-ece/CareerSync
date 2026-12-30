package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateSystemSettingRequest {
    @NotBlank
    private String settingValue;
    private String description;
}
