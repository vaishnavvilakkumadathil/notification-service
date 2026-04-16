package com.booking.notification.service;

import com.booking.common.exception.ResourceNotFoundException;
import com.booking.notification.client.IpGeolocationClient;
import com.booking.notification.dto.CreateNotificationRequest;
import com.booking.notification.dto.NotificationResponse;
import com.booking.notification.model.Notification;
import com.booking.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final IpGeolocationClient ipGeolocationClient;

    public NotificationResponse createNotification(CreateNotificationRequest request) {
        log.info("Creating notification for user: {}", request.getUserId());

        Notification notification = new Notification();
        notification.setNotificationId(UUID.randomUUID().toString());
        notification.setUserId(request.getUserId());
        notification.setMessage(request.getMessage());
        notification.setNotificationType(request.getNotificationType());
        notification.setRelatedEntityId(request.getRelatedEntityId());
        notification.setIpAddress(request.getIpAddress());

        // Fetch IP geolocation data
        if (request.getIpAddress() != null && !request.getIpAddress().isEmpty()) {
            try {
                IpGeolocationClient.GeolocationData geoData =
                        ipGeolocationClient.getGeolocationData(request.getIpAddress());
                notification.setCountry(geoData.getCountry());
                notification.setCity(geoData.getCity());
                notification.setRegion(geoData.getRegionName());
                log.info("Geolocation data added: country={}, city={}", geoData.getCountry(), geoData.getCity());
            } catch (Exception e) {
                log.error("Failed to fetch geolocation data: {}", e.getMessage());
                notification.setCountry("Unknown");
            }
        } else {
            notification.setCountry("Unknown");
        }

        notification.setSent(true);
        notification.setCreatedAt(LocalDateTime.now());

        Notification savedNotification = notificationRepository.save(notification);
        log.info("Notification created successfully: {}", savedNotification.getNotificationId());

        return mapToResponse(savedNotification);
    }

    public NotificationResponse getNotificationById(String notificationId) {
        log.info("Fetching notification by ID: {}", notificationId);
        Notification notification = notificationRepository.findByNotificationId(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        return mapToResponse(notification);
    }

    public List<NotificationResponse> getNotificationsByUserId(String userId) {
        log.info("Fetching notifications for user: {}", userId);
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public void deleteNotification(String notificationId) {
        log.info("Deleting notification: {}", notificationId);
        Notification notification = notificationRepository.findByNotificationId(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        notificationRepository.delete(notification);
        log.info("Notification deleted successfully: {}", notificationId);
    }

    private NotificationResponse mapToResponse(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setNotificationId(notification.getNotificationId());
        response.setUserId(notification.getUserId());
        response.setMessage(notification.getMessage());
        response.setNotificationType(notification.getNotificationType());
        response.setRelatedEntityId(notification.getRelatedEntityId());
        response.setIpAddress(notification.getIpAddress());
        response.setCountry(notification.getCountry());
        response.setCity(notification.getCity());
        response.setRegion(notification.getRegion());
        response.setSent(notification.isSent());
        response.setCreatedAt(notification.getCreatedAt());
        return response;
    }
}
