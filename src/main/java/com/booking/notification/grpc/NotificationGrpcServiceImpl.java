package com.booking.notification.grpc;

import com.booking.notification.client.IpGeolocationClient;
import com.booking.notification.model.Notification;
import com.booking.notification.repository.NotificationRepository;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class NotificationGrpcServiceImpl extends NotificationServiceGrpc.NotificationServiceImplBase {

    private final NotificationRepository notificationRepository;
    private final IpGeolocationClient ipGeolocationClient;

    @Override
    public void createNotification(CreateNotificationRequest request,
                                   StreamObserver<CreateNotificationResponse> responseObserver) {
        log.info("gRPC CreateNotification called for userId: {}", request.getUserId());

        try {
            Notification notification = new Notification();
            notification.setNotificationId(UUID.randomUUID().toString());
            notification.setUserId(request.getUserId());
            notification.setMessage(request.getMessage());

            // Parse notification type
            try {
                notification.setNotificationType(
                        Notification.NotificationType.valueOf(request.getNotificationType()));
            } catch (IllegalArgumentException e) {
                notification.setNotificationType(Notification.NotificationType.SYSTEM_NOTIFICATION);
            }

            notification.setRelatedEntityId(request.getRelatedEntityId());
            notification.setIpAddress(request.getIpAddress());

            // Fetch IP geolocation data
            String country = "Unknown";
            if (request.getIpAddress() != null && !request.getIpAddress().isEmpty()) {
                try {
                    IpGeolocationClient.GeolocationData geoData =
                            ipGeolocationClient.getGeolocationData(request.getIpAddress());
                    notification.setCountry(geoData.getCountry());
                    notification.setCity(geoData.getCity());
                    notification.setRegion(geoData.getRegionName());
                    country = geoData.getCountry();
                    log.info("Geolocation data added: country={}", country);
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

            CreateNotificationResponse response = CreateNotificationResponse.newBuilder()
                    .setNotificationId(savedNotification.getNotificationId())
                    .setSent(true)
                    .setCountry(country)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
            log.info("gRPC CreateNotification successful: {}", savedNotification.getNotificationId());
        } catch (Exception e) {
            log.error("Error creating notification via gRPC: {}", e.getMessage());
            responseObserver.onError(e);
        }
    }

    @Override
    public void getNotificationById(GetNotificationByIdRequest request,
                                    StreamObserver<GetNotificationByIdResponse> responseObserver) {
        log.info("gRPC GetNotificationById called for notificationId: {}", request.getNotificationId());

        Optional<Notification> notificationOpt = notificationRepository.findByNotificationId(request.getNotificationId());

        if (notificationOpt.isPresent()) {
            Notification notification = notificationOpt.get();
            GetNotificationByIdResponse response = GetNotificationByIdResponse.newBuilder()
                    .setNotificationId(notification.getNotificationId())
                    .setUserId(notification.getUserId())
                    .setMessage(notification.getMessage())
                    .setNotificationType(notification.getNotificationType().name())
                    .setCountry(notification.getCountry() != null ? notification.getCountry() : "Unknown")
                    .setSent(notification.isSent())
                    .setCreatedAt(notification.getCreatedAt().toString())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
            log.info("GetNotificationById successful: {}", request.getNotificationId());
        } else {
            log.error("Notification not found: {}", request.getNotificationId());
            responseObserver.onError(new RuntimeException("Notification not found: " + request.getNotificationId()));
        }
    }

    @Override
    public void getNotificationsByUserId(GetNotificationsByUserIdRequest request,
                                         StreamObserver<GetNotificationsByUserIdResponse> responseObserver) {
        log.info("gRPC GetNotificationsByUserId called for userId: {}", request.getUserId());

        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(request.getUserId());

        GetNotificationsByUserIdResponse.Builder responseBuilder = GetNotificationsByUserIdResponse.newBuilder();

        for (Notification notification : notifications) {
            GetNotificationByIdResponse notificationResponse = GetNotificationByIdResponse.newBuilder()
                    .setNotificationId(notification.getNotificationId())
                    .setUserId(notification.getUserId())
                    .setMessage(notification.getMessage())
                    .setNotificationType(notification.getNotificationType().name())
                    .setCountry(notification.getCountry() != null ? notification.getCountry() : "Unknown")
                    .setSent(notification.isSent())
                    .setCreatedAt(notification.getCreatedAt().toString())
                    .build();
            responseBuilder.addNotifications(notificationResponse);
        }

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
        log.info("GetNotificationsByUserId successful: {} notifications found", notifications.size());
    }
}
