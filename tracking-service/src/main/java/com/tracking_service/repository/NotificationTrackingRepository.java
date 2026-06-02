package com.tracking_service.repository;

import com.tracking_service.entity.NotificationTracking;
import com.tracking_service.entity.TrackingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationTrackingRepository extends JpaRepository<NotificationTracking, Long> {

    List<NotificationTracking> findByNotificationId(String notificationId);

    List<NotificationTracking> findByUserId(String userId);

    long countByStatus(TrackingStatus status);
}
