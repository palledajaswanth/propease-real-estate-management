package com.realestate.visit.service;

import com.realestate.visit.dto.*;
import com.realestate.visit.entity.SiteVisit;
import com.realestate.visit.entity.VisitStatus;
import com.realestate.visit.event.VisitEvent;
import com.realestate.visit.exception.ApiException;
import com.realestate.visit.repository.SiteVisitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class VisitService {

    private static final Logger log = LoggerFactory.getLogger(VisitService.class);

    private final SiteVisitRepository siteVisitRepository;
    private final RestClient restClient;
    private final KafkaTemplate<String, VisitEvent> kafkaTemplate;

    @Value("${services.property-url}")
    private String propertyServiceUrl;

    @Value("${services.user-url}")
    private String userServiceUrl;

    @Value("${app.kafka.topics.visit-events:visit-events}")
    private String visitEventsTopic;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public VisitService(SiteVisitRepository siteVisitRepository,
                        RestClient restClient,
                        KafkaTemplate<String, VisitEvent> kafkaTemplate) {
        this.siteVisitRepository = siteVisitRepository;
        this.restClient = restClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    public SiteVisit scheduleVisit(Long customerId, ScheduleVisitRequest request) {
        validateFutureDateTime(request.getVisitDate(), request.getVisitTime());

        PropertySummaryDto property;
        try {
            String propUri = UriComponentsBuilder.fromUriString(propertyServiceUrl)
                    .pathSegment("internal", "properties", String.valueOf(request.getPropertyId()))
                    .toUriString();
            log.debug("Fetching property summary from PropertyService for visit propertyId={}", request.getPropertyId());
            property = restClient.get()
                    .uri(propUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(PropertySummaryDto.class);
        } catch (Exception e) {
            log.warn("Property lookup failed for visit propertyId={}", request.getPropertyId());
            throw new ApiException(HttpStatus.NOT_FOUND, "Property not found");
        }

        if (property == null || property.getOwnerId() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Property not found");
        }
        if (!"AVAILABLE".equalsIgnoreCase(property.getStatus())) {
            log.warn("Visit rejected: propertyId={} has status={}", property.getId(), property.getStatus());
            throw new ApiException(HttpStatus.BAD_REQUEST, "Visits can only be scheduled for AVAILABLE properties");
        }

        String customerName = "Customer #" + customerId;
        String customerPhone = "";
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
                customerPhone = user.getPhone();
            }
        } catch (Exception ex) {
            log.warn("Could not fetch customer details from UserService for customerId={}", customerId);
        }

        SiteVisit visit = new SiteVisit();
        visit.setPropertyId(property.getId());
        visit.setPropertyTitle(property.getTitle());
        visit.setCustomerId(customerId);
        visit.setCustomerName(customerName);
        visit.setCustomerPhone(customerPhone);
        visit.setListerId(property.getOwnerId());
        visit.setVisitDate(request.getVisitDate());
        visit.setVisitTime(request.getVisitTime());
        visit.setNotes(request.getNotes() != null ? request.getNotes().trim() : "");
        visit.setStatus(VisitStatus.REQUESTED);
        visit.setCreatedAt(LocalDateTime.now());
        visit.setUpdatedAt(LocalDateTime.now());

        SiteVisit saved = siteVisitRepository.save(visit);
        log.info("Scheduled site visitId={}, propertyId={}, customerId={}, date={}, time={}",
                saved.getId(), saved.getPropertyId(), customerId, saved.getVisitDate(), saved.getVisitTime());

        publishVisitEvent(new VisitEvent(
                property.getOwnerId(),
                "VISIT_REQUEST",
                "New Site Visit Request",
                customerName + " requested a visit for \"" + property.getTitle() + "\" on "
                        + request.getVisitDate() + " at " + request.getVisitTime(),
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    public List<SiteVisit> getMyVisits(Long customerId) {
        return siteVisitRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<SiteVisit> getReceivedVisits(Long listerId) {
        return siteVisitRepository.findByListerIdOrderByCreatedAtDesc(listerId);
    }

    public SiteVisit cancelVisit(Long visitId, Long customerId) {
        SiteVisit visit = siteVisitRepository.findById(visitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Visit not found"));

        if (!visit.getCustomerId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only cancel your own visits");
        }
        if (visit.getStatus() == VisitStatus.CANCELLED
                || visit.getStatus() == VisitStatus.REJECTED
                || visit.getStatus() == VisitStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Visit cannot be cancelled in its current status");
        }

        visit.setStatus(VisitStatus.CANCELLED);
        visit.setUpdatedAt(LocalDateTime.now());
        SiteVisit saved = siteVisitRepository.save(visit);
        log.info("Cancelled site visitId={}, customerId={}", visitId, customerId);

        publishVisitEvent(new VisitEvent(
                visit.getListerId(),
                "VISIT_STATUS",
                "Site Visit Cancelled",
                visit.getCustomerName() + " cancelled their visit for \"" + visit.getPropertyTitle() + "\"",
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    public SiteVisit updateVisitStatus(Long visitId, Long listerId, UpdateVisitStatusRequest request) {
        SiteVisit visit = siteVisitRepository.findById(visitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Visit not found"));

        if (!visit.getListerId().equals(listerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage visits for your own properties");
        }

        VisitStatus newStatus;
        try {
            newStatus = VisitStatus.valueOf(request.getStatus().trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid visit status. Use APPROVED, REJECTED, or COMPLETED");
        }

        if (visit.getStatus() == VisitStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot update a visit already cancelled by the customer");
        }

        if (newStatus == VisitStatus.APPROVED) {
            validateFutureDateTime(visit.getVisitDate(), visit.getVisitTime());
            checkApprovedConflict(visit.getPropertyId(), visit.getVisitDate(), visit.getVisitTime(), visit.getId());
        } else if (newStatus == VisitStatus.COMPLETED && visit.getStatus() != VisitStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only an APPROVED visit can be marked COMPLETED");
        }

        visit.setStatus(newStatus);
        if (request.getListerNotes() != null) {
            visit.setListerNotes(request.getListerNotes().trim());
        }
        visit.setUpdatedAt(LocalDateTime.now());
        SiteVisit saved = siteVisitRepository.save(visit);
        log.info("Updated site visitId={} to status={} by listerId={}", visitId, newStatus, listerId);

        publishVisitEvent(new VisitEvent(
                visit.getCustomerId(),
                "VISIT_STATUS",
                "Site Visit " + newStatus.name(),
                "Your visit for \"" + visit.getPropertyTitle() + "\" on "
                        + visit.getVisitDate() + " at " + visit.getVisitTime() + " is now " + newStatus.name() + ".",
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    public SiteVisit rescheduleVisit(Long visitId, Long listerId, RescheduleVisitRequest request) {
        SiteVisit visit = siteVisitRepository.findById(visitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Visit not found"));

        if (!visit.getListerId().equals(listerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only reschedule visits for your own properties");
        }
        if (visit.getStatus() == VisitStatus.CANCELLED || visit.getStatus() == VisitStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot reschedule a cancelled or completed visit");
        }

        validateFutureDateTime(request.getVisitDate(), request.getVisitTime());

        if (request.isApprove()) {
            checkApprovedConflict(visit.getPropertyId(), request.getVisitDate(), request.getVisitTime(), visit.getId());
            visit.setStatus(VisitStatus.APPROVED);
        } else {
            visit.setStatus(VisitStatus.REQUESTED);
        }

        visit.setVisitDate(request.getVisitDate());
        visit.setVisitTime(request.getVisitTime());
        if (request.getListerNotes() != null) {
            visit.setListerNotes(request.getListerNotes().trim());
        }
        visit.setUpdatedAt(LocalDateTime.now());
        SiteVisit saved = siteVisitRepository.save(visit);
        log.info("Rescheduled site visitId={} to {} {} (status={}) by listerId={}",
                visitId, saved.getVisitDate(), saved.getVisitTime(), saved.getStatus(), listerId);

        publishVisitEvent(new VisitEvent(
                visit.getCustomerId(),
                "VISIT_STATUS",
                "Site Visit Rescheduled",
                "Your visit for \"" + visit.getPropertyTitle() + "\" was rescheduled to "
                        + saved.getVisitDate() + " at " + saved.getVisitTime() + " (" + saved.getStatus() + ").",
                saved.getId(),
                saved.getPropertyId()
        ));

        return saved;
    }

    @Transactional
    public void deleteByPropertyId(Long propertyId) {
        siteVisitRepository.deleteByPropertyId(propertyId);
        log.info("Deleted site visits associated with propertyId={}", propertyId);
    }

    public Map<String, Long> getAdminStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("REQUESTED", siteVisitRepository.countByStatus(VisitStatus.REQUESTED));
        stats.put("APPROVED", siteVisitRepository.countByStatus(VisitStatus.APPROVED));
        stats.put("REJECTED", siteVisitRepository.countByStatus(VisitStatus.REJECTED));
        stats.put("CANCELLED", siteVisitRepository.countByStatus(VisitStatus.CANCELLED));
        stats.put("COMPLETED", siteVisitRepository.countByStatus(VisitStatus.COMPLETED));
        stats.put("total", siteVisitRepository.count());
        return stats;
    }

    private void validateFutureDateTime(LocalDate date, LocalTime time) {
        LocalDateTime dt = LocalDateTime.of(date, time);
        if (!dt.isAfter(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Visit date and time must be in the future (no past dates)");
        }
    }

    private void checkApprovedConflict(Long propertyId, LocalDate date, LocalTime time, Long currentVisitId) {
        boolean conflict = siteVisitRepository.existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot(
                propertyId, date, time, VisitStatus.APPROVED, currentVisitId);
        if (conflict) {
            log.warn("Visit approval conflict: propertyId={}, date={}, time={}", propertyId, date, time);
            throw new ApiException(HttpStatus.CONFLICT,
                    "Another visit is already APPROVED for this property at that date and time");
        }
    }

    private void publishVisitEvent(VisitEvent event) {
        try {
            kafkaTemplate.send(visitEventsTopic, String.valueOf(event.getVisitId()), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish VisitEvent type={} visitId={} to Kafka: {}",
                                    event.getEventType(), event.getVisitId(), ex.getMessage());
                        } else {
                            log.info("Published VisitEvent type={} visitId={} to topic={}",
                                    event.getEventType(), event.getVisitId(), visitEventsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Kafka unavailable while publishing VisitEvent type={} visitId={}: {}",
                    event.getEventType(), event.getVisitId(), ex.getMessage());
        }
    }
}
