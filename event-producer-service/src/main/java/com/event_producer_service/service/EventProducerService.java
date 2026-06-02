package com.event_producer_service.service;

import com.event_producer_service.model.NotificationEvent;
import com.event_producer_service.repository.NotificationEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class EventProducerService {

    private final NotificationEventRepository repository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String eventsTopic;

    public EventProducerService(
            NotificationEventRepository repository,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${notification.topics.events:notification.events}") String eventsTopic) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.eventsTopic = eventsTopic;
    }

    public NotificationEvent send(NotificationEvent event) {
        if (event.getNotificationId() == null || event.getNotificationId().isBlank()) {
            event.setNotificationId(UUID.randomUUID().toString());
        }
        if (event.getCreatedAt() == null) {
            event.setCreatedAt(LocalDateTime.now());
        }
        NotificationEvent saved = repository.save(event);
        kafkaTemplate.send(eventsTopic, saved.getNotificationId(), saved);
        return saved;
    }
}
