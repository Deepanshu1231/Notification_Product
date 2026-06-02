package com.tracking_service.controller;

import com.tracking_service.dto.TrackingStatsResponse;
import com.tracking_service.entity.NotificationTracking;
import com.tracking_service.service.TrackingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping("/{notificationId}")
    public ResponseEntity<List<NotificationTracking>> getByNotificationId(@PathVariable String notificationId) {
        List<NotificationTracking> records = trackingService.findByNotificationId(notificationId);
        if (records.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(records);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationTracking>> getByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(trackingService.findByUserId(userId));
    }

    @GetMapping("/stats")
    public ResponseEntity<TrackingStatsResponse> getStats() {
        return ResponseEntity.ok(trackingService.getStats());
    }
}
