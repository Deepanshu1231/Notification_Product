package com.notification_router_service.consumer;

import com.notification_router_service.model.NotificationEvent;
import com.notification_router_service.service.RouterService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventConsumer {

    private final RouterService routerService;

    public NotificationEventConsumer(RouterService routerService) {
        this.routerService = routerService;
    }

    @KafkaListener(topics = "notification.events", groupId = "notification-router-group")
    public void consume(NotificationEvent event) {
        routerService.routeEvent(event);
    }
}
