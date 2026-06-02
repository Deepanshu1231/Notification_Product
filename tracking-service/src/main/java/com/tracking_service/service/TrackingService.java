package com.tracking_service.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tracking_service.dto.TrackingStatsResponse;
import com.tracking_service.entity.NotificationTracking;
import com.tracking_service.entity.TrackingStatus;
import com.tracking_service.repository.NotificationTrackingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrackingService {

    private final NotificationTrackingRepository repository;
    private final ObjectMapper objectMapper;

    public TrackingService(NotificationTrackingRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public NotificationTracking saveFromKafkaMessage(String message, String topic) {
        try {
            JsonNode root = objectMapper.readTree(message);
            JsonNode eventNode = unwrapEvent(root);

            NotificationTracking tracking = new NotificationTracking();
            tracking.setNotificationId(readText(eventNode, "notificationId"));
            tracking.setUserId(readText(eventNode, "userId"));
            tracking.setChannel(resolveChannel(eventNode, topic));
            tracking.setRecipient(readText(eventNode, "recipient"));
            tracking.setStatus(resolveStatus(root, topic));

            return repository.save(tracking);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to save tracking event from topic " + topic, exception);
        }
    }

    public List<NotificationTracking> findByNotificationId(String notificationId) {
        return repository.findByNotificationId(notificationId);
    }

    public List<NotificationTracking> findByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    public TrackingStatsResponse getStats() {
        long delivered = repository.countByStatus(TrackingStatus.DELIVERED);
        long failed = repository.countByStatus(TrackingStatus.FAILED);
        long total = repository.count();

        return new TrackingStatsResponse(total, delivered, failed);
    }

    private JsonNode unwrapEvent(JsonNode root) {
        if (root.hasNonNull("originalEvent")) {
            return root.get("originalEvent");
        }
        if (root.hasNonNull("event")) {
            return root.get("event");
        }
        if (root.hasNonNull("payload")) {
            return root.get("payload");
        }
        return root;
    }

    private String readText(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null || value.isNull()) {
            return "UNKNOWN";
        }
        return value.asText();
    }

    private String resolveChannel(JsonNode eventNode, String topic) {
        if (eventNode.hasNonNull("channel")) {
            return eventNode.get("channel").asText();
        }
        if ("notification.email".equals(topic)) {
            return "EMAIL";
        }
        if ("notification.sms".equals(topic)) {
            return "SMS";
        }
        if ("notification.push".equals(topic)) {
            return "PUSH";
        }
        return "UNKNOWN";
    }

    private TrackingStatus resolveStatus(JsonNode root, String topic) {
        if ("notification.dead-letter".equals(topic)) {
            return TrackingStatus.FAILED;
        }
        if (root.hasNonNull("status") && "FAILED".equalsIgnoreCase(root.get("status").asText())) {
            return TrackingStatus.FAILED;
        }
        return TrackingStatus.DELIVERED;
    }
}
