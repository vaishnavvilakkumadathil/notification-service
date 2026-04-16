package com.booking.notification.dto;

import com.booking.notification.model.Notification;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationResponse {

    private String notificationId;
    private String userId;
    private String message;
    private Notification.NotificationType notificationType;
    private String relatedEntityId;
    private String ipAddress;
    private String country;
    private String city;
    private String region;
    private boolean sent;
    private LocalDateTime createdAt;
}
