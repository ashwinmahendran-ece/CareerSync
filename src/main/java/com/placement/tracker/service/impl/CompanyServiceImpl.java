package com.placement.tracker.service.impl;

import com.placement.tracker.request.CreateCompanyRequest;
import com.placement.tracker.request.UpdateCompanyRequest;
import com.placement.tracker.request.VerifyCompanyRequest;
import com.placement.tracker.dto.response.CompanyResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.Company;
import com.placement.tracker.entity.User;
import com.placement.tracker.enums.VerificationStatus;
import com.placement.tracker.exception.DuplicateResourceException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.CompanyRepository;
import com.placement.tracker.repository.UserRepository;
import com.placement.tracker.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable("companies")
    public List<CompanyResponse> getAllCompanies() {
        Map<Long, Long> driveCounts = loadDriveCountsByCompany();
        return companyRepository.findAllNotDeleted().stream()
                .map(c -> toResponse(c, driveCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CompanyResponse> getCompanies(VerificationStatus verificationStatus, String search, int page, int size) {
        String s = (search == null || search.isBlank()) ? null : search.trim();
        Page<Company> result = companyRepository.findWithFilters(
                verificationStatus, s, PageRequest.of(page, size, Sort.by("name").ascending()));
        Map<Long, Long> driveCounts = loadDriveCountsByCompany();
        return PagedResponse.from(result.map(c -> toResponse(c, driveCounts.getOrDefault(c.getId(), 0L))));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "companies", key = "#id")
    public CompanyResponse getCompanyById(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));
        long driveCount = loadDriveCountsByCompany().getOrDefault(id, 0L);
        return toResponse(company, driveCount);
    }

    @Override
    @CacheEvict(value = {"companies", "upcomingDrives", "adminDashboard"}, allEntries = true)
    public CompanyResponse createCompany(CreateCompanyRequest request) {
        if (companyRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("A company named '" + request.getName() + "' already exists.");
        }

        Company company = Company.builder()
                .name(request.getName())
                .description(request.getDescription())
                .websiteUrl(request.getWebsiteUrl())
                .logoUrl(request.getLogoUrl())
                .industry(request.getIndustry())
                .headquarters(request.getHeadquarters())
                .contactEmail(request.getContactEmail())
                .contactPerson(request.getContactPerson())
                .contactPhone(request.getContactPhone())
                .recruiterDesignation(request.getRecruiterDesignation())
                .companySize(request.getCompanySize())
                .verificationStatus(VerificationStatus.PENDING)
                .build();

        return toResponse(companyRepository.save(company), 0L);
    }

    @Override
    @CacheEvict(value = {"companies", "upcomingDrives", "adminDashboard"}, allEntries = true)
    public CompanyResponse updateCompany(Long id, UpdateCompanyRequest request) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));

        if (request.getName() != null) company.setName(request.getName());
        if (request.getDescription() != null) company.setDescription(request.getDescription());
        if (request.getWebsiteUrl() != null) company.setWebsiteUrl(request.getWebsiteUrl());
        if (request.getLogoUrl() != null) company.setLogoUrl(request.getLogoUrl());
        if (request.getIndustry() != null) company.setIndustry(request.getIndustry());
        if (request.getHeadquarters() != null) company.setHeadquarters(request.getHeadquarters());
        if (request.getContactEmail() != null) company.setContactEmail(request.getContactEmail());
        if (request.getContactPerson() != null) company.setContactPerson(request.getContactPerson());
        if (request.getContactPhone() != null) company.setContactPhone(request.getContactPhone());
        if (request.getRecruiterDesignation() != null) company.setRecruiterDesignation(request.getRecruiterDesignation());
        if (request.getCompanySize() != null) company.setCompanySize(request.getCompanySize());
        if (request.getIsActive() != null) company.setIsActive(request.getIsActive());

        long driveCount = loadDriveCountsByCompany().getOrDefault(id, 0L);
        return toResponse(companyRepository.save(company), driveCount);
    }

    @Override
    @CacheEvict(value = {"companies", "upcomingDrives", "adminDashboard"}, allEntries = true)
    public CompanyResponse verifyCompany(Long id, VerifyCompanyRequest request, Long adminUserId) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        company.setVerificationStatus(request.getVerificationStatus());
        company.setVerificationRemarks(request.getRemarks());
        company.setVerifiedBy(admin);
        company.setVerifiedAt(LocalDateTime.now());
        long driveCount = loadDriveCountsByCompany().getOrDefault(id, 0L);
        return toResponse(companyRepository.save(company), driveCount);
    }

    @Override
    @CacheEvict(value = {"companies", "upcomingDrives", "adminDashboard"}, allEntries = true)
    public void deleteCompany(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));
        company.setIsActive(false);
        company.setIsDeleted(true);
        company.setDeletedAt(LocalDateTime.now());
        companyRepository.save(company);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CompanyResponse> getActiveCompanies(int page, int size) {
        Page<Company> result = companyRepository.findByIsActive(
                true, PageRequest.of(page, size, Sort.by("name").ascending()));
        Map<Long, Long> driveCounts = loadDriveCountsByCompany();
        return PagedResponse.from(result.map(c -> toResponse(c, driveCounts.getOrDefault(c.getId(), 0L))));
    }

    private Map<Long, Long> loadDriveCountsByCompany() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : companyRepository.countDrivesGroupedByCompany()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    private CompanyResponse toResponse(Company c, long totalDrives) {
        return CompanyResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .websiteUrl(c.getWebsiteUrl())
                .logoUrl(c.getLogoUrl())
                .industry(c.getIndustry())
                .headquarters(c.getHeadquarters())
                .contactEmail(c.getContactEmail())
                .contactPerson(c.getContactPerson())
                .contactPhone(c.getContactPhone())
                .recruiterDesignation(c.getRecruiterDesignation())
                .companySize(c.getCompanySize())
                .verificationStatus(c.getVerificationStatus())
                .verificationRemarks(c.getVerificationRemarks())
                .verifiedAt(c.getVerifiedAt())
                .isActive(c.getIsActive())
                .totalDrives(totalDrives)
                .createdAt(c.getCreatedAt())
                .build();
    }
}
