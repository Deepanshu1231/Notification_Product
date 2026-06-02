package com.notificationengine.eventproducer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eventproducerdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.kafka.bootstrap-servers=localhost:9092"
})
@AutoConfigureMockMvc
class EventProducerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void testSendNotification_EmailChannel_Returns201() throws Exception {
        mockMvc.perform(post("/api/events/send")
                        .contentType("application/json")
                        .content("""
                                {
                                  "notificationId": "email-1",
                                  "userId": "user-1",
                                  "channel": "EMAIL",
                                  "recipient": "user@example.com",
                                  "message": "Hello"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notificationId", notNullValue()))
                .andExpect(jsonPath("$.channel").value("EMAIL"));
    }

    @Test
    void testSendNotification_SmsChannel_Returns201() throws Exception {
        mockMvc.perform(post("/api/events/send")
                        .contentType("application/json")
                        .content("""
                                {
                                  "notificationId": "sms-1",
                                  "userId": "user-1",
                                  "channel": "SMS",
                                  "recipient": "+15555550100",
                                  "message": "Hello"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("SMS"));
    }

    @Test
    void testSendNotification_AutoGeneratesNotificationId() throws Exception {
        mockMvc.perform(post("/api/events/send")
                        .contentType("application/json")
                        .content("""
                                {
                                  "userId": "user-2",
                                  "channel": "EMAIL",
                                  "recipient": "user2@example.com",
                                  "message": "Hello"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notificationId", notNullValue()));
    }

    @Test
    void testSendNotification_AutoSetsCreatedAt() throws Exception {
        mockMvc.perform(post("/api/events/send")
                        .contentType("application/json")
                        .content("""
                                {
                                  "notificationId": "created-1",
                                  "userId": "user-3",
                                  "channel": "PUSH",
                                  "recipient": "push-token",
                                  "message": "Hello"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt", notNullValue()));
    }

    @Test
    void testSendNotification_InvalidChannel_Returns201() throws Exception {
        mockMvc.perform(post("/api/events/send")
                        .contentType("application/json")
                        .content("""
                                {
                                  "notificationId": "invalid-1",
                                  "userId": "user-4",
                                  "channel": "WHATSAPP",
                                  "recipient": "+15555550101",
                                  "message": "Hello"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("WHATSAPP"));
    }
}
