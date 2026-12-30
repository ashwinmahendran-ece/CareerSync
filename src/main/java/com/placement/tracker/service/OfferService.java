package com.placement.tracker.service;

import com.placement.tracker.dto.response.OfferResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.enums.OfferStatus;
import com.placement.tracker.request.CreateOfferRequest;
import com.placement.tracker.request.RespondOfferRequest;

import java.util.List;

public interface OfferService {
    OfferResponse createOffer(CreateOfferRequest request, Long adminUserId);
    OfferResponse respondToOffer(Long offerId, RespondOfferRequest request, Long studentUserId);
    OfferResponse revokeOffer(Long offerId, String remarks, Long adminUserId);
    List<OfferResponse> getMyOffers(Long studentUserId);
    PagedResponse<OfferResponse> getAllOffers(OfferStatus status, int page, int size);
}
