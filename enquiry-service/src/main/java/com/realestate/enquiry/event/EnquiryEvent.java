package com.realestate.enquiry.event;

/**
 * Event published to Kafka when an enquiry is created or replied to.
 */
public class EnquiryEvent {

    private Long recipientUserId;
    private String eventType;
    private String title;
    private String message;
    private Long enquiryId;
    private Long propertyId;

    public EnquiryEvent() {
    }

    public EnquiryEvent(Long recipientUserId, String eventType, String title, String message, Long enquiryId, Long propertyId) {
        this.recipientUserId = recipientUserId;
        this.eventType = eventType;
        this.title = title;
        this.message = message;
        this.enquiryId = enquiryId;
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

    public Long getEnquiryId() {
        return enquiryId;
    }

    public void setEnquiryId(Long enquiryId) {
        this.enquiryId = enquiryId;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }
}
