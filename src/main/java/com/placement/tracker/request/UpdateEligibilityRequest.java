package com.placement.tracker.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateEligibilityRequest {

    @NotNull
    private Boolean isPlacementEligible;

    private String reason;
}
