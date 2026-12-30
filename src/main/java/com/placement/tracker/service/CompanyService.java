package com.placement.tracker.service;

import com.placement.tracker.request.CreateCompanyRequest;
import com.placement.tracker.request.UpdateCompanyRequest;
import com.placement.tracker.request.VerifyCompanyRequest;
import com.placement.tracker.dto.response.CompanyResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.enums.VerificationStatus;

import java.util.List;

public interface CompanyService {
    List<CompanyResponse> getAllCompanies();
    PagedResponse<CompanyResponse> getCompanies(VerificationStatus verificationStatus, String search, int page, int size);
    CompanyResponse getCompanyById(Long id);
    CompanyResponse createCompany(CreateCompanyRequest request);
    CompanyResponse updateCompany(Long id, UpdateCompanyRequest request);
    CompanyResponse verifyCompany(Long id, VerifyCompanyRequest request, Long adminUserId);
    void deleteCompany(Long id);
    PagedResponse<CompanyResponse> getActiveCompanies(int page, int size);
}
