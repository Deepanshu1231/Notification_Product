package com.notificationengine.router;

import com.notification_router_service.model.NotificationEvent;
import com.notification_router_service.service.DeduplicationService;
import com.notification_router_service.service.RouterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouterServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private DeduplicationService deduplicationService;

    @InjectMocks
    private RouterService routerService;

    @Test
    void testRouteEvent_EmailChannel_PublishesToEmailTopic() {
        NotificationEvent event = event("email-1", "EMAIL");
        when(deduplicationService.isDuplicate("email-1")).thenReturn(false);

        routerService.routeEvent(event);

        verify(kafkaTemplate).send("notification.email", "email-1", event);
    }

    @Test
    void testRouteEvent_SmsChannel_PublishesToSmsTopic() {
        NotificationEvent event = event("sms-1", "SMS");
        when(deduplicationService.isDuplicate("sms-1")).thenReturn(false);

        routerService.routeEvent(event);

        verify(kafkaTemplate).send("notification.sms", "sms-1", event);
    }

    @Test
    void testRouteEvent_PushChannel_PublishesToPushTopic() {
        NotificationEvent event = event("push-1", "PUSH");
        when(deduplicationService.isDuplicate("push-1")).thenReturn(false);

        routerService.routeEvent(event);

        verify(kafkaTemplate).send("notification.push", "push-1", event);
    }

    @Test
    void testRouteEvent_DuplicateEvent_NotPublished() {
        NotificationEvent event = event("duplicate-1", "EMAIL");
        when(deduplicationService.isDuplicate("duplicate-1")).thenReturn(false, true);

        routerService.routeEvent(event);
        routerService.routeEvent(event);

        verify(kafkaTemplate, times(1)).send("notification.email", "duplicate-1", event);
    }

    @Test
    void testRouteEvent_UnknownChannel_NotPublished() {
        NotificationEvent event = event("unknown-1", "WHATSAPP");
        when(deduplicationService.isDuplicate("unknown-1")).thenReturn(false);

        routerService.routeEvent(event);

        verify(kafkaTemplate, never()).send("notification.email", "unknown-1", event);
        verify(kafkaTemplate, never()).send("notification.sms", "unknown-1", event);
        verify(kafkaTemplate, never()).send("notification.push", "unknown-1", event);
    }

    private NotificationEvent event(String notificationId, String channel) {
        NotificationEvent event = new NotificationEvent();
        event.setNotificationId(notificationId);
        event.setUserId("user-1");
        event.setChannel(channel);
        event.setRecipient("recipient");
        event.setMessage("message");
        return event;
    }
}
