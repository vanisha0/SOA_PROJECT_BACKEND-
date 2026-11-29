package com.freshcart.notification;

import com.freshcart.notification.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtService jwtService;

    @Test
    void storedNotificationIsVisibleToItsOwnerOnly() throws Exception {
        String owner = "Bearer " + jwtService.generateToken(55L, "o@freshcart.com", "CUSTOMER");
        String other = "Bearer " + jwtService.generateToken(56L, "x@freshcart.com", "CUSTOMER");

        mvc.perform(post("/internal/notifications").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":55,\"orderId\":1,\"type\":\"ORDER_PLACED\",\"message\":\"Order confirmed\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/notifications/my").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("ORDER_PLACED"));
        mvc.perform(get("/api/notifications/my").header("Authorization", other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/notifications/my")).andExpect(status().isUnauthorized());
    }
}
