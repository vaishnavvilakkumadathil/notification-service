package com.booking.notification.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "notifications")
public class Notification {

    @Id
    private String id;

    @Indexed(unique = true)
    private String notificationId;

    @Indexed
    private String userId;

    private String message;
    private NotificationType notificationType;
    private String relatedEntityId;

    // IP Geolocation data
    private String ipAddress;
    private String country;
    private String city;
    private String region;

    private boolean sent;
    private LocalDateTime createdAt;

    public enum NotificationType {
        BOOKING_CREATED,
        BOOKING_UPDATED,
        BOOKING_CANCELLED,
        TRIP_REMINDER,
        SYSTEM_NOTIFICATION
    }
}
