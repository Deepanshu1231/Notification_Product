package com.notificationengine.pushworker.service;

import com.notificationengine.pushworker.model.DeliveryResult;
import com.notificationengine.pushworker.model.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class RetryAwarePushService {

    private static final Logger logger = LoggerFactory.getLogger(RetryAwarePushService.class);

    private final PushDeliveryService deliveryService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String deadLetterTopic;

    public RetryAwarePushService(
            PushDeliveryService deliveryService,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${notification.topics.dead-letter}") String deadLetterTopic) {
        this.deliveryService = deliveryService;
        this.kafkaTemplate = kafkaTemplate;
        this.deadLetterTopic = deadLetterTopic;
    }

    @Retryable(
            retryFor = IllegalStateException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 60000, multiplier = 5.0, maxDelay = 1800000)
    )
    public DeliveryResult deliverWithRetry(NotificationEvent event) {
        return deliveryService.deliver(event);
    }

    @Recover
    public DeliveryResult recover(IllegalStateException exception, NotificationEvent event) {
        logger.error("PUSH delivery failed after retries for notificationId={}", event.getNotificationId(), exception);
        DeliveryResult result = new DeliveryResult();
        result.setNotificationId(event.getNotificationId());
        result.setUserId(event.getUserId());
        result.setChannel("PUSH");
        result.setRecipient(event.getRecipient());
        result.setStatus("FAILED");
        result.setErrorMessage(exception.getMessage());
        result.setDeliveredAt(LocalDateTime.now());
        kafkaTemplate.send(deadLetterTopic, event.getNotificationId(), result);
        return result;
    }
}
