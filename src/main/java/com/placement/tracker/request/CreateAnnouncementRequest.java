package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateAnnouncementRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    private Boolean isGlobal = false;
    private Long driveId;
    private String targetDepartments;
}
