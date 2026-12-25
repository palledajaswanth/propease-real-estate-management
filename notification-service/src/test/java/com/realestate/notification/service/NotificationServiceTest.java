package com.realestate.notification.service;

import com.realestate.notification.dto.CreateNotificationRequest;
import com.realestate.notification.entity.Notification;
import com.realestate.notification.exception.ApiException;
import com.realestate.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    @Test
    void create_savesUnreadNotification() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(15L);
            return n;
        });

        CreateNotificationRequest req = new CreateNotificationRequest();
        req.setUserId(2L);
        req.setType("NEW_ENQUIRY");
        req.setTitle("New Enquiry");
        req.setMessage("Hello");
        req.setReferenceId(8L);

        Notification saved = notificationService.create(req);
        assertEquals(15L, saved.getId());
        assertFalse(saved.isRead());
    }

    @Test
    void markAsRead_wrongOwner_throwsForbidden() {
        Notification n = new Notification();
        n.setId(15L);
        n.setUserId(2L);
        when(notificationRepository.findById(15L)).thenReturn(Optional.of(n));

        ApiException ex = assertThrows(ApiException.class, () -> notificationService.markAsRead(15L, 5L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
