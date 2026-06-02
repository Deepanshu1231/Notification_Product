package com.notification_router_service.service;

import com.notification_router_service.model.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class RouterService {

    private static final Logger logger = LoggerFactory.getLogger(RouterService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final DeduplicationService deduplicationService;

    public RouterService(KafkaTemplate<String, Object> kafkaTemplate, DeduplicationService deduplicationService) {
        this.kafkaTemplate = kafkaTemplate;
        this.deduplicationService = deduplicationService;
    }

    public void routeEvent(NotificationEvent event) {
        if (deduplicationService.isDuplicate(event.getNotificationId())) {
            logger.info("Duplicate notification skipped notificationId={}", event.getNotificationId());
            return;
        }

        String topic = resolveTopic(event.getChannel());
        if (topic == null) {
            logger.warn("Unknown notification channel skipped channel={}", event.getChannel());
            return;
        }

        kafkaTemplate.send(topic, event.getNotificationId(), event);
    }

    private String resolveTopic(String channel) {
        if ("EMAIL".equalsIgnoreCase(channel)) {
            return "notification.email";
        }
        if ("SMS".equalsIgnoreCase(channel)) {
            return "notification.sms";
        }
        if ("PUSH".equalsIgnoreCase(channel)) {
            return "notification.push";
        }
        return null;
    }
}
