package com.placement.tracker.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RespondOfferRequest {
    @NotNull
    private Boolean accept;
    private String remarks;
}
