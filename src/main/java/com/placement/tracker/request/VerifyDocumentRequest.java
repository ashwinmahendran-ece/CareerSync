package com.placement.tracker.request;

import com.placement.tracker.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VerifyDocumentRequest {
    @NotNull
    private VerificationStatus verificationStatus;
    private String remarks;
}
