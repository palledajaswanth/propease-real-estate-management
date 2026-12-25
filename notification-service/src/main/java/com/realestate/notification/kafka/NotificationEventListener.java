package com.realestate.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.realestate.notification.dto.CreateNotificationRequest;
import com.realestate.notification.event.EnquiryEvent;
import com.realestate.notification.event.VisitEvent;
import com.realestate.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes EnquiryEvent and VisitEvent messages from Kafka and saves in-app notifications.
 * Malformed or incomplete messages are logged and discarded cleanly without infinite retries.
 */
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public NotificationEventListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topics.enquiry-events:enquiry-events}", groupId = "${spring.kafka.consumer.group-id:notification-group}")
    public void handleEnquiryEvent(String payload) {
        try {
            EnquiryEvent event = objectMapper.readValue(payload, EnquiryEvent.class);
            if (!isValid(event.getRecipientUserId(), event.getEventType(), event.getTitle(), event.getMessage())) {
                log.error("Discarding invalid EnquiryEvent with missing required fields");
                return;
            }
            CreateNotificationRequest req = new CreateNotificationRequest();
            req.setUserId(event.getRecipientUserId());
            req.setType(event.getEventType());
            req.setTitle(event.getTitle());
            req.setMessage(event.getMessage());
            req.setReferenceId(event.getEnquiryId());

            notificationService.create(req);
            log.info("Processed EnquiryEvent from Kafka: eventType={}, recipientUserId={}, enquiryId={}",
                    event.getEventType(), event.getRecipientUserId(), event.getEnquiryId());
        } catch (Exception ex) {
            log.error("Failed to process EnquiryEvent message from Kafka (discarded): {}", ex.getMessage());
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.visit-events:visit-events}", groupId = "${spring.kafka.consumer.group-id:notification-group}")
    public void handleVisitEvent(String payload) {
        try {
            VisitEvent event = objectMapper.readValue(payload, VisitEvent.class);
            if (!isValid(event.getRecipientUserId(), event.getEventType(), event.getTitle(), event.getMessage())) {
                log.error("Discarding invalid VisitEvent with missing required fields");
                return;
            }
            CreateNotificationRequest req = new CreateNotificationRequest();
            req.setUserId(event.getRecipientUserId());
            req.setType(event.getEventType());
            req.setTitle(event.getTitle());
            req.setMessage(event.getMessage());
            req.setReferenceId(event.getVisitId());

            notificationService.create(req);
            log.info("Processed VisitEvent from Kafka: eventType={}, recipientUserId={}, visitId={}",
                    event.getEventType(), event.getRecipientUserId(), event.getVisitId());
        } catch (Exception ex) {
            log.error("Failed to process VisitEvent message from Kafka (discarded): {}", ex.getMessage());
        }
    }

    private boolean isValid(Long recipientUserId, String eventType, String title, String message) {
        return recipientUserId != null
                && eventType != null && !eventType.isBlank()
                && title != null && !title.isBlank()
                && message != null && !message.isBlank();
    }
}
