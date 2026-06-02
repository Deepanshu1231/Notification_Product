package com.notificationengine.pushworker.service;

import com.notificationengine.pushworker.model.DeliveryResult;
import com.notificationengine.pushworker.model.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PushDeliveryService {

    private static final Logger logger = LoggerFactory.getLogger(PushDeliveryService.class);
    private static final double FAILURE_RATE = 0.30;

    public DeliveryResult deliver(NotificationEvent event) {
        logger.info("Attempting PUSH delivery for notificationId={}", event.getNotificationId());
        if (ThreadLocalRandom.current().nextDouble() < FAILURE_RATE) {
            throw new IllegalStateException("Simulated PUSH provider failure");
        }

        DeliveryResult result = new DeliveryResult();
        result.setNotificationId(event.getNotificationId());
        result.setUserId(event.getUserId());
        result.setChannel("PUSH");
        result.setRecipient(event.getRecipient());
        result.setStatus("DELIVERED");
        result.setDeliveredAt(LocalDateTime.now());
        logger.info("PUSH delivered for notificationId={}", event.getNotificationId());
        return result;
    }
}
