package com.placement.tracker.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateAnnouncementRequest {

    @NotBlank @Size(max = 200)
    private String title;

    @NotBlank @Size(max = 5000)
    private String content;

    private Boolean isGlobal = false;
    private Long driveId;

    @Size(max = 500)
    private String targetDepartments;
}
