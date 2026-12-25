package com.realestate.property.service;

import com.realestate.property.dto.DealRequest;
import com.realestate.property.dto.UserSummaryDto;
import com.realestate.property.entity.Deal;
import com.realestate.property.entity.ListingType;
import com.realestate.property.entity.Property;
import com.realestate.property.entity.PropertyStatus;
import com.realestate.property.exception.ApiException;
import com.realestate.property.repository.DealRepository;
import com.realestate.property.repository.PropertyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DealService {

    private static final Logger log = LoggerFactory.getLogger(DealService.class);

    private final DealRepository dealRepository;
    private final PropertyRepository propertyRepository;
    private final RestClient restClient;

    @Value("${services.user-url}")
    private String userServiceUrl;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public DealService(DealRepository dealRepository,
                       PropertyRepository propertyRepository,
                       RestClient restClient) {
        this.dealRepository = dealRepository;
        this.propertyRepository = propertyRepository;
        this.restClient = restClient;
    }

    @Transactional
    public Deal recordDeal(Long listerId, DealRequest request) {
        Property property = propertyRepository.findById(request.getPropertyId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Property not found"));

        if (!property.getOwnerId().equals(listerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only record deals for your own properties");
        }

        if (property.getStatus() == PropertyStatus.SOLD || property.getStatus() == PropertyStatus.RENTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A deal has already been recorded for this property");
        }

        ListingType dealType = property.getListingType();
        if (dealType == ListingType.RENT) {
            if (request.getLeaseStartDate() == null || request.getLeaseEndDate() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Lease start and end dates are required for rental deals");
            }
            if (!request.getLeaseEndDate().isAfter(request.getLeaseStartDate())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Lease end date must be after lease start date");
            }
        }

        String email = request.getCustomerEmail().trim().toLowerCase();
        Long customerId = null;
        String customerName = request.getCustomerName() != null ? request.getCustomerName().trim() : "";

        // Lookup customer details from UserService
        try {
            String lookupUri = UriComponentsBuilder.fromUriString(userServiceUrl)
                    .path("/internal/users/by-email")
                    .queryParam("email", email)
                    .toUriString();
            log.debug("Looking up customer in UserService for deal on propertyId={}", property.getId());
            UserSummaryDto customer = restClient.get()
                    .uri(lookupUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(UserSummaryDto.class);
            if (customer != null) {
                customerId = customer.getId();
                if (customerName.isEmpty()) {
                    customerName = customer.getFullName();
                }
            }
        } catch (Exception ex) {
            log.warn("Customer lookup via UserService failed/not found for propertyId={}", property.getId());
        }

        if (customerName.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Customer not found by email. Enter a registered customer email or provide customer name.");
        }

        Deal deal = new Deal();
        deal.setProperty(property);
        deal.setPropertyTitle(property.getTitle());
        deal.setListerId(listerId);
        deal.setCustomerId(customerId);
        deal.setCustomerName(customerName);
        deal.setCustomerEmail(email);
        deal.setDealType(dealType);
        deal.setAmount(request.getAmount());
        deal.setDealDate(request.getDealDate());
        if (dealType == ListingType.RENT) {
            deal.setLeaseStartDate(request.getLeaseStartDate());
            deal.setLeaseEndDate(request.getLeaseEndDate());
        }
        deal.setNotes(request.getNotes() != null ? request.getNotes().trim() : "");
        deal.setCreatedAt(LocalDateTime.now());

        Deal savedDeal = dealRepository.save(deal);

        // Update property status to SOLD or RENTED so it disappears from search
        property.setStatus(dealType == ListingType.RENT ? PropertyStatus.RENTED : PropertyStatus.SOLD);
        property.setUpdatedAt(LocalDateTime.now());
        propertyRepository.save(property);

        log.info("Recorded dealId={}, dealType={}, propertyId={}, listerId={}, customerId={}",
                savedDeal.getId(), dealType, property.getId(), listerId, customerId);
        return savedDeal;
    }

    public List<Deal> getMyDeals(Long listerId) {
        return dealRepository.findByListerIdOrderByCreatedAtDesc(listerId);
    }
}
