package com.placement.tracker.service.impl;

import com.placement.tracker.dto.response.OfferResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.*;
import com.placement.tracker.enums.ApplicationStatus;
import com.placement.tracker.enums.OfferStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.DuplicateResourceException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.request.CreateOfferRequest;
import com.placement.tracker.request.RespondOfferRequest;
import com.placement.tracker.service.EmailService;
import com.placement.tracker.service.NotificationService;
import com.placement.tracker.service.OfferService;
import com.placement.tracker.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OfferServiceImpl implements OfferService {

    private final OfferRepository offerRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final SystemSettingService settingService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Override
    public OfferResponse createOffer(CreateOfferRequest request, Long adminUserId) {
        PlacementApplication app = applicationRepository.findById(request.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", request.getApplicationId()));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        if (offerRepository.findByApplicationId(app.getId()).isPresent()) {
            throw new DuplicateResourceException("An offer already exists for this application.");
        }
        if (app.getStatus() == ApplicationStatus.WITHDRAWN || app.getStatus() == ApplicationStatus.REJECTED) {
            throw new BadRequestException("Cannot create an offer for a " + app.getStatus() + " application.");
        }

        Offer offer = Offer.builder()
                .application(app)
                .student(app.getStudent())
                .drive(app.getDrive())
                .roleTitle(request.getRoleTitle() != null && !request.getRoleTitle().isBlank()
                        ? request.getRoleTitle()
                        : app.getDrive().getJobRole())
                .ctc(request.getCtc())
                .baseSalary(request.getBaseSalary())
                .joiningBonus(request.getJoiningBonus())
                .location(request.getLocation() != null ? request.getLocation() : app.getDrive().getLocation())
                .joiningDate(request.getJoiningDate())
                .offerExpiryDate(request.getOfferExpiryDate())
                .offerLetterUrl(request.getOfferLetterUrl())
                .adminRemarks(request.getAdminRemarks())
                .status(OfferStatus.PENDING)
                .createdBy(admin)
                .build();
        offer = offerRepository.save(offer);

        ApplicationStatus prev = app.getStatus();
        app.setStatus(ApplicationStatus.OFFER_RECEIVED);
        app.setOfferCtc(request.getCtc());
        app.setOfferLetterUrl(request.getOfferLetterUrl());
        app.setUpdatedBy(admin);
        applicationRepository.save(app);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(app)
                .fromStatus(prev)
                .toStatus(ApplicationStatus.OFFER_RECEIVED)
                .changedBy(admin)
                .remarks("Offer issued with CTC " + request.getCtc() + " LPA")
                .build());

        Long studentUserId = app.getStudent().getUser().getId();
        String companyName = app.getDrive().getCompany().getName();
        notificationService.sendNotification(
                studentUserId,
                "Offer Received: " + companyName,
                "Congratulations! You received an offer for " + offer.getRoleTitle() + " at " + companyName
                        + " (CTC: " + offer.getCtc() + " LPA).",
                "OFFER_RECEIVED",
                offer.getId());

        emailService.sendOfferCongratulatoryEmail(
                app.getStudent().getUser().getEmail(),
                app.getStudent().getUser().getName(),
                companyName,
                offer.getRoleTitle(),
                offer.getCtc());

        return toResponse(offer);
    }

    @Override
    public OfferResponse respondToOffer(Long offerId, RespondOfferRequest request, Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer", offerId));

        if (!offer.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("You do not have permission to respond to this offer.");
        }
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new BadRequestException("This offer has already been " + offer.getStatus() + ".");
        }
        if (offer.getOfferExpiryDate() != null && offer.getOfferExpiryDate().isBefore(LocalDate.now())) {
            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);
            throw new BadRequestException("This offer has expired.");
        }

        PlacementApplication app = offer.getApplication();
        ApplicationStatus prev = app.getStatus();

        if (Boolean.TRUE.equals(request.getAccept())) {
            int maxOffers = settingService.getIntValue("MAX_OFFERS_PER_STUDENT", 1);
            long acceptedCount = offerRepository.countByStudentIdAndStatus(student.getId(), OfferStatus.ACCEPTED);
            if (acceptedCount >= maxOffers) {
                throw new BadRequestException("You have reached the maximum allowed accepted offers (" + maxOffers + ").");
            }

            offer.setStatus(OfferStatus.ACCEPTED);
            app.setStatus(ApplicationStatus.OFFER_ACCEPTED);

            student.setIsPlaced(true);
            student.setPlacedCompany(offer.getDrive().getCompany().getName());
            student.setPlacedCtc(offer.getCtc());
            student.setPlacedDate(LocalDate.now());
            studentRepository.save(student);
        } else {
            offer.setStatus(OfferStatus.DECLINED);
            app.setStatus(ApplicationStatus.OFFER_DECLINED);
        }

        offer.setStudentRemarks(request.getRemarks());
        offer.setRespondedAt(LocalDateTime.now());
        offerRepository.save(offer);
        applicationRepository.save(app);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(app)
                .fromStatus(prev)
                .toStatus(app.getStatus())
                .changedBy(student.getUser())
                .remarks(Boolean.TRUE.equals(request.getAccept()) ? "Student accepted offer" : "Student declined offer")
                .build());

        return toResponse(offer);
    }

    @Override
    public OfferResponse revokeOffer(Long offerId, String remarks, Long adminUserId) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer", offerId));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        offer.setStatus(OfferStatus.REVOKED);
        offer.setAdminRemarks(remarks);
        offerRepository.save(offer);

        PlacementApplication app = offer.getApplication();
        ApplicationStatus prev = app.getStatus();
        app.setStatus(ApplicationStatus.REJECTED);
        app.setRejectionReason(remarks != null ? remarks : "Offer revoked by placement office");
        app.setUpdatedBy(admin);
        applicationRepository.save(app);

        historyRepository.save(ApplicationStatusHistory.builder()
                .application(app)
                .fromStatus(prev)
                .toStatus(ApplicationStatus.REJECTED)
                .changedBy(admin)
                .remarks("Offer revoked: " + (remarks != null ? remarks : ""))
                .build());

        return toResponse(offer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getMyOffers(Long studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for this user."));
        return offerRepository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<OfferResponse> getAllOffers(OfferStatus status, int page, int size) {
        Page<Offer> result = (status == null)
                ? offerRepository.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()))
                : offerRepository.findByStatus(status, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PagedResponse.from(result.map(this::toResponse));
    }

    private OfferResponse toResponse(Offer o) {
        return OfferResponse.builder()
                .id(o.getId())
                .applicationId(o.getApplication().getId())
                .studentId(o.getStudent().getId())
                .studentName(o.getStudent().getUser().getName())
                .rollNumber(o.getStudent().getRollNumber())
                .driveId(o.getDrive().getId())
                .companyName(o.getDrive().getCompany().getName())
                .roleTitle(o.getRoleTitle())
                .ctc(o.getCtc())
                .baseSalary(o.getBaseSalary())
                .joiningBonus(o.getJoiningBonus())
                .location(o.getLocation())
                .joiningDate(o.getJoiningDate())
                .offerExpiryDate(o.getOfferExpiryDate())
                .offerLetterUrl(o.getOfferLetterUrl())
                .status(o.getStatus())
                .studentRemarks(o.getStudentRemarks())
                .adminRemarks(o.getAdminRemarks())
                .respondedAt(o.getRespondedAt())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
