package com.tracking_service.kafka;

import com.tracking_service.service.TrackingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class TrackingConsumer {

    private final TrackingService trackingService;

    public TrackingConsumer(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @KafkaListener(
            topics = {
                    "notification.email",
                    "notification.sms",
                    "notification.push",
                    "notification.dead-letter"
            },
            groupId = "tracking-service-group"
    )
    public void consume(String message, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        trackingService.saveFromKafkaMessage(message, topic);
    }
}
