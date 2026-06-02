package com.notificationengine.smsworker.consumer;

import com.notificationengine.smsworker.model.NotificationEvent;
import com.notificationengine.smsworker.service.RetryAwareSmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SmsEventConsumer {

    private static final Logger logger = LoggerFactory.getLogger(SmsEventConsumer.class);

    private final RetryAwareSmsService smsService;

    public SmsEventConsumer(RetryAwareSmsService smsService) {
        this.smsService = smsService;
    }

    @KafkaListener(topics = "notification.sms", groupId = "sms-worker-group")
    public void consume(NotificationEvent event) {
        logger.info("Received SMS event notificationId={}", event.getNotificationId());
        smsService.deliverWithRetry(event);
    }
}
