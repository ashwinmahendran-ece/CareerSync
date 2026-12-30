package com.placement.tracker.entity;

import com.placement.tracker.enums.OfferStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "offers", indexes = {
        @Index(name = "idx_offer_student", columnList = "student_id"),
        @Index(name = "idx_offer_app", columnList = "application_id"),
        @Index(name = "idx_offer_status", columnList = "status")
})
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private PlacementApplication application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drive_id", nullable = false)
    private PlacementDrive drive;

    @Column(name = "role_title", nullable = false)
    private String roleTitle;

    @Column(name = "ctc", nullable = false)
    private Double ctc;

    @Column(name = "base_salary")
    private Double baseSalary;

    @Column(name = "joining_bonus")
    private Double joiningBonus;

    @Column(name = "location")
    private String location;

    @Column(name = "joining_date")
    private LocalDate joiningDate;

    @Column(name = "offer_expiry_date")
    private LocalDate offerExpiryDate;

    @Column(name = "offer_letter_url")
    private String offerLetterUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private OfferStatus status = OfferStatus.PENDING;

    @Column(name = "student_remarks", columnDefinition = "TEXT")
    private String studentRemarks;

    @Column(name = "admin_remarks", columnDefinition = "TEXT")
    private String adminRemarks;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
