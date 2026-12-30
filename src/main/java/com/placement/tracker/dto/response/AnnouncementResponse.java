package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AnnouncementResponse {
    private Long id;
    private String title;
    private String content;
    private Boolean isGlobal;
    private Long driveId;
    private String driveName;
    private String createdByName;
    private String targetDepartments;
    private Boolean isActive;
    private LocalDateTime createdAt;
}
