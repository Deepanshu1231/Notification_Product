package com.notificationengine.smsworker.service;

import com.notificationengine.smsworker.model.DeliveryResult;
import com.notificationengine.smsworker.model.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class SmsDeliveryService {

    private static final Logger logger = LoggerFactory.getLogger(SmsDeliveryService.class);
    private static final double FAILURE_RATE = 0.30;

    public DeliveryResult deliver(NotificationEvent event) {
        logger.info("Attempting SMS delivery for notificationId={}", event.getNotificationId());
        if (ThreadLocalRandom.current().nextDouble() < FAILURE_RATE) {
            throw new IllegalStateException("Simulated SMS provider failure");
        }

        DeliveryResult result = new DeliveryResult();
        result.setNotificationId(event.getNotificationId());
        result.setUserId(event.getUserId());
        result.setChannel("SMS");
        result.setRecipient(event.getRecipient());
        result.setStatus("DELIVERED");
        result.setDeliveredAt(LocalDateTime.now());
        logger.info("SMS delivered for notificationId={}", event.getNotificationId());
        return result;
    }
}
