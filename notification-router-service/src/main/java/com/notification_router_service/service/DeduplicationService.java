package com.notification_router_service.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class DeduplicationService {

    private final StringRedisTemplate redisTemplate;

    public DeduplicationService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean isDuplicate(String notificationId) {
        Boolean firstSeen = redisTemplate.opsForValue()
                .setIfAbsent("notif:sent:" + notificationId, "true", Duration.ofHours(24));
        return !Boolean.TRUE.equals(firstSeen);
    }
}
