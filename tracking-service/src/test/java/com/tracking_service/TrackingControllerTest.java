package com.tracking_service;

import com.tracking_service.entity.NotificationTracking;
import com.tracking_service.entity.TrackingStatus;
import com.tracking_service.repository.NotificationTrackingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:trackingdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.kafka.bootstrap-servers=localhost:9092"
})
@AutoConfigureMockMvc
class TrackingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationTrackingRepository repository;

    @Test
    void testGetByNotificationId_Found_Returns200() throws Exception {
        repository.save(record("notif-1", "user-1", "EMAIL"));

        mockMvc.perform(get("/api/tracking/notif-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].notificationId").value("notif-1"));
    }

    @Test
    void testGetByNotificationId_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/api/tracking/nonexistent-id"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetByUserId_Returns200() throws Exception {
        repository.save(record("notif-2", "user-2", "SMS"));
        repository.save(record("notif-3", "user-2", "PUSH"));

        mockMvc.perform(get("/api/tracking/user/user-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void testGetStats_Returns200() throws Exception {
        mockMvc.perform(get("/api/tracking/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").exists());
    }

    private NotificationTracking record(String notificationId, String userId, String channel) {
        NotificationTracking tracking = new NotificationTracking();
        tracking.setNotificationId(notificationId);
        tracking.setUserId(userId);
        tracking.setChannel(channel);
        tracking.setRecipient("recipient");
        tracking.setStatus(TrackingStatus.DELIVERED);
        return tracking;
    }
}
