package com.placement.tracker.entity;

import com.placement.tracker.enums.DriveStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "placement_drives", indexes = {
        @Index(name = "idx_drives_status", columnList = "status"),
        @Index(name = "idx_drives_deadline", columnList = "registration_deadline"),
        @Index(name = "idx_drives_company", columnList = "company_id")
})
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlacementDrive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "job_role", nullable = false)
    private String jobRole;

    @Column(name = "job_description", columnDefinition = "TEXT")
    private String jobDescription;

    @Column(name = "job_type")
    private String jobType;

    @Column(name = "location")
    private String location;

    @Column(name = "ctc_offered")
    private Double ctcOffered;

    @Column(name = "stipend")
    private Double stipend;

    @Column(name = "min_cgpa")
    private Double minCgpa;

    @Column(name = "max_backlogs")
    @Builder.Default
    private Integer maxBacklogs = 0;

    @Column(name = "eligible_departments", columnDefinition = "TEXT")
    private String eligibleDepartments;

    @Column(name = "eligible_batches", columnDefinition = "TEXT")
    private String eligibleBatches;

    @Column(name = "eligible_courses", columnDefinition = "TEXT")
    private String eligibleCourses;

    @Column(name = "eligible_graduation_years", columnDefinition = "TEXT")
    private String eligibleGraduationYears;

    @Column(name = "required_documents", columnDefinition = "TEXT")
    private String requiredDocuments;

    @Column(name = "application_start_date")
    private LocalDate applicationStartDate;

    @Column(name = "registration_deadline")
    private LocalDate registrationDeadline;

    @Column(name = "drive_date")
    private LocalDate driveDate;

    @Column(name = "skills_required", columnDefinition = "TEXT")
    private String skillsRequired;

    @Column(name = "bond_details", columnDefinition = "TEXT")
    private String bondDetails;

    @Column(name = "service_agreement_months")
    private Integer serviceAgreementMonths;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private DriveStatus status = DriveStatus.UPCOMING;

    @Column(name = "rounds_info", columnDefinition = "TEXT")
    private String roundsInfo;

    @Column(name = "max_applications")
    private Integer maxApplications;

    @Column(name = "is_deleted")
    @Builder.Default
    private Boolean isDeleted = false;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @OneToMany(mappedBy = "drive", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PlacementApplication> applications = new ArrayList<>();

    @OneToMany(mappedBy = "drive", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Announcement> announcements = new ArrayList<>();
}
