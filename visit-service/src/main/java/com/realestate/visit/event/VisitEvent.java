package com.realestate.visit.event;

/**
 * Event published to Kafka when a site visit is requested, cancelled, approved, rejected, or rescheduled.
 */
public class VisitEvent {

    private Long recipientUserId;
    private String eventType;
    private String title;
    private String message;
    private Long visitId;
    private Long propertyId;

    public VisitEvent() {
    }

    public VisitEvent(Long recipientUserId, String eventType, String title, String message, Long visitId, Long propertyId) {
        this.recipientUserId = recipientUserId;
        this.eventType = eventType;
        this.title = title;
        this.message = message;
        this.visitId = visitId;
        this.propertyId = propertyId;
    }

    public Long getRecipientUserId() {
        return recipientUserId;
    }

    public void setRecipientUserId(Long recipientUserId) {
        this.recipientUserId = recipientUserId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getVisitId() {
        return visitId;
    }

    public void setVisitId(Long visitId) {
        this.visitId = visitId;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }
}
