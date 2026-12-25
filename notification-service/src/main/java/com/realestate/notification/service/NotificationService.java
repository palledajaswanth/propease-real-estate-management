package com.realestate.notification.service;

import com.realestate.notification.dto.CreateNotificationRequest;
import com.realestate.notification.entity.Notification;
import com.realestate.notification.exception.ApiException;
import com.realestate.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification create(CreateNotificationRequest request) {
        Notification notification = new Notification();
        notification.setUserId(request.getUserId());
        notification.setType(request.getType());
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setReferenceId(request.getReferenceId());
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        Notification saved = notificationRepository.save(notification);
        log.info("Created notificationId={}, userId={}, type={}, referenceId={}",
                saved.getId(), saved.getUserId(), saved.getType(), saved.getReferenceId());
        return saved;
    }

    public List<Notification> getMyNotifications(Long userId) {
        log.debug("Fetching notifications for userId={}", userId);
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Notification markAsRead(Long id, Long userId) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));

        if (!notification.getUserId().equals(userId)) {
            log.warn("Unauthorized markAsRead attempt: notificationId={}, actorUserId={}", id, userId);
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update your own notifications");
        }

        notification.setRead(true);
        Notification saved = notificationRepository.save(notification);
        log.debug("Marked notificationId={} as read for userId={}", id, userId);
        return saved;
    }

    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
        log.info("Marked {} notifications as read for userId={}", unread.size(), userId);
    }
}
