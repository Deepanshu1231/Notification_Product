package com.event_producer_service.controller;

import com.event_producer_service.model.NotificationEvent;
import com.event_producer_service.service.EventProducerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventProducerController {

    private final EventProducerService eventProducerService;

    public EventProducerController(EventProducerService eventProducerService) {
        this.eventProducerService = eventProducerService;
    }

    @PostMapping("/send")
    public ResponseEntity<NotificationEvent> send(@RequestBody NotificationEvent event) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventProducerService.send(event));
    }
}
