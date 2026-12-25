package com.realestate.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.realestate.notification.dto.CreateNotificationRequest;
import com.realestate.notification.entity.Notification;
import com.realestate.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    @Mock
    private NotificationService notificationService;

    private NotificationEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new NotificationEventListener(notificationService, new ObjectMapper());
    }

    @Test
    void handleEnquiryEvent_validJson_createsNotification() {
        when(notificationService.create(any(CreateNotificationRequest.class))).thenReturn(new Notification());

        String payload = """
                {"recipientUserId":2,"eventType":"NEW_ENQUIRY","title":"New Enquiry","message":"Body","enquiryId":8,"propertyId":1}
                """;
        listener.handleEnquiryEvent(payload);

        ArgumentCaptor<CreateNotificationRequest> captor = ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertEquals(2L, captor.getValue().getUserId());
        assertEquals("NEW_ENQUIRY", captor.getValue().getType());
        assertEquals(8L, captor.getValue().getReferenceId());
    }

    @Test
    void handleVisitEvent_validJson_createsNotification() {
        when(notificationService.create(any(CreateNotificationRequest.class))).thenReturn(new Notification());

        String payload = """
                {"recipientUserId":5,"eventType":"VISIT_STATUS","title":"Site Visit APPROVED","message":"Confirmed","visitId":11,"propertyId":1}
                """;
        listener.handleVisitEvent(payload);

        ArgumentCaptor<CreateNotificationRequest> captor = ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertEquals(5L, captor.getValue().getUserId());
        assertEquals("VISIT_STATUS", captor.getValue().getType());
        assertEquals(11L, captor.getValue().getReferenceId());
    }

    @Test
    void handleBadMessages_malformedOrMissingFields_discardedSafely() {
        listener.handleEnquiryEvent("not-valid-json");
        listener.handleVisitEvent("{\"title\":\"Missing required fields\"}");

        verifyNoInteractions(notificationService);
    }
}
