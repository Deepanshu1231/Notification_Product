package com.notificationengine.pushworker.consumer;

import com.notificationengine.pushworker.model.NotificationEvent;
import com.notificationengine.pushworker.service.RetryAwarePushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PushEventConsumer {

    private static final Logger logger = LoggerFactory.getLogger(PushEventConsumer.class);

    private final RetryAwarePushService pushService;

    public PushEventConsumer(RetryAwarePushService pushService) {
        this.pushService = pushService;
    }

    @KafkaListener(topics = "notification.push", groupId = "push-worker-group")
    public void consume(NotificationEvent event) {
        logger.info("Received PUSH event notificationId={}", event.getNotificationId());
        pushService.deliverWithRetry(event);
    }
}
