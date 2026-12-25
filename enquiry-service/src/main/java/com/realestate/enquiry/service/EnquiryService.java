package com.realestate.enquiry.service;

import com.realestate.enquiry.dto.CreateEnquiryRequest;
import com.realestate.enquiry.dto.PropertySummaryDto;
import com.realestate.enquiry.dto.UserSummaryDto;
import com.realestate.enquiry.entity.Enquiry;
import com.realestate.enquiry.entity.EnquiryStatus;
import com.realestate.enquiry.event.EnquiryEvent;
import com.realestate.enquiry.exception.ApiException;
import com.realestate.enquiry.repository.EnquiryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EnquiryService {

    private static final Logger log = LoggerFactory.getLogger(EnquiryService.class);

    private final EnquiryRepository enquiryRepository;
    private final RestClient restClient;
    private final KafkaTemplate<String, EnquiryEvent> kafkaTemplate;

    @Value("${services.property-url}")
    private String propertyServiceUrl;

    @Value("${services.user-url}")
    private String userServiceUrl;

    @Value("${app.kafka.topics.enquiry-events:enquiry-events}")
    private String enquiryEventsTopic;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public EnquiryService(EnquiryRepository enquiryRepository,
                          RestClient restClient,
                          KafkaTemplate<String, EnquiryEvent> kafkaTemplate) {
        this.enquiryRepository = enquiryRepository;
        this.restClient = restClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    public Enquiry createEnquiry(Long customerId, CreateEnquiryRequest request) {
        PropertySummaryDto property;
        try {
            String propUri = UriComponentsBuilder.fromUriString(propertyServiceUrl)
                    .pathSegment("internal", "properties", String.valueOf(request.getPropertyId()))
                    .toUriString();
            log.debug("Fetching property summary from PropertyService for propertyId={}", request.getPropertyId());
            property = restClient.get()
                    .uri(propUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(PropertySummaryDto.class);
        } catch (Exception e) {
            log.warn("Property lookup failed for enquiry propertyId={}", request.getPropertyId());
            throw new ApiException(HttpStatus.NOT_FOUND, "Property not found");
        }

        if (property == null || property.getOwnerId() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Property not found");
        }

        String customerName = "Customer #" + customerId;
        String customerEmail = "";
        try {
            String userUri = UriComponentsBuilder.fromUriString(userServiceUrl)
                    .pathSegment("internal", "users", String.valueOf(customerId))
                    .toUriString();
            log.debug("Fetching customer profile from UserService for customerId={}", customerId);
            UserSummaryDto user = restClient.get()
                    .uri(userUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(UserSummaryDto.class);
            if (user != null) {
                customerName = user.getFullName();
                customerEmail = user.getEmail();
            }
        } catch (Exception ex) {
            log.warn("Could not fetch customer details from UserService for customerId={}", customerId);
        }

        Enquiry enquiry = new Enquiry();
        enquiry.setPropertyId(property.getId());
        enquiry.setPropertyTitle(property.getTitle());
        enquiry.setCustomerId(customerId);
        enquiry.setCustomerName(customerName);
        enquiry.setCustomerEmail(customerEmail);
        enquiry.setListerId(property.getOwnerId());
        enquiry.setMessage(request.getMessage().trim());
        enquiry.setStatus(EnquiryStatus.NEW);
        enquiry.setCreatedAt(LocalDateTime.now());

        Enquiry saved = enquiryRepository.save(enquiry);
        log.info("Created enquiryId={}, propertyId={}, customerId={}, listerId={}",
                saved.getId(), saved.getPropertyId(), customerId, saved.getListerId());

        // Publish in-app notification event asynchronously to Kafka
        publishEnquiryEvent(new EnquiryEvent(
                property.getOwnerId(),
                "NEW_ENQUIRY",
                "New Enquiry Received",
                customerName + " sent an enquiry for \"" + property.getTitle() + "\"",
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    public List<Enquiry> getMyEnquiries(Long customerId) {
        return enquiryRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<Enquiry> getReceivedEnquiries(Long listerId) {
        return enquiryRepository.findByListerIdOrderByCreatedAtDesc(listerId);
    }

    public Enquiry replyEnquiry(Long enquiryId, Long listerId, String replyText) {
        Enquiry enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));

        if (!enquiry.getListerId().equals(listerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only reply to enquiries for your own properties");
        }
        if (enquiry.getStatus() == EnquiryStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot reply to a closed enquiry");
        }

        enquiry.setReply(replyText.trim());
        enquiry.setStatus(EnquiryStatus.RESPONDED);
        enquiry.setRepliedAt(LocalDateTime.now());
        Enquiry saved = enquiryRepository.save(enquiry);
        log.info("Replied to enquiryId={}, listerId={}, status=RESPONDED", enquiryId, listerId);

        // Publish reply notification event asynchronously to Kafka
        publishEnquiryEvent(new EnquiryEvent(
                enquiry.getCustomerId(),
                "ENQUIRY_REPLY",
                "Enquiry Reply Received",
                "You received a reply for \"" + enquiry.getPropertyTitle() + "\": " + enquiry.getReply(),
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    public Enquiry closeEnquiry(Long enquiryId, Long listerId) {
        Enquiry enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));

        if (!enquiry.getListerId().equals(listerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only close enquiries for your own properties");
        }

        enquiry.setStatus(EnquiryStatus.CLOSED);
        Enquiry saved = enquiryRepository.save(enquiry);
        log.info("Closed enquiryId={}, listerId={}", enquiryId, listerId);
        return saved;
    }

    @Transactional
    public void deleteByPropertyId(Long propertyId) {
        enquiryRepository.deleteByPropertyId(propertyId);
        log.info("Deleted enquiries associated with propertyId={}", propertyId);
    }

    public Map<String, Long> getAdminStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("NEW", enquiryRepository.countByStatus(EnquiryStatus.NEW));
        stats.put("RESPONDED", enquiryRepository.countByStatus(EnquiryStatus.RESPONDED));
        stats.put("CLOSED", enquiryRepository.countByStatus(EnquiryStatus.CLOSED));
        stats.put("total", enquiryRepository.count());
        return stats;
    }

    private void publishEnquiryEvent(EnquiryEvent event) {
        try {
            kafkaTemplate.send(enquiryEventsTopic, String.valueOf(event.getEnquiryId()), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish EnquiryEvent type={} enquiryId={} to Kafka: {}",
                                    event.getEventType(), event.getEnquiryId(), ex.getMessage());
                        } else {
                            log.info("Published EnquiryEvent type={} enquiryId={} to topic={}",
                                    event.getEventType(), event.getEnquiryId(), enquiryEventsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Kafka unavailable while publishing EnquiryEvent type={} enquiryId={}: {}",
                    event.getEventType(), event.getEnquiryId(), ex.getMessage());
        }
    }
}
