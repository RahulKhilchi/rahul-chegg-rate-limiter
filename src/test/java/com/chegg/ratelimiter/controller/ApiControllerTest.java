package com.chegg.ratelimiter.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testGeneralEndpointRateLimit() throws Exception {
        String clientIp = "192.168.1.1";
        int limit = 20;

        // First 20 requests should pass
        for (int i = 0; i < limit; i++) {
            mockMvc.perform(get("/api/general").with(request -> {
                request.setRemoteAddr(clientIp);
                return request;
            }))
            .andExpect(status().isOk())
            .andExpect(header().exists("X-RateLimit-Limit"))
            .andExpect(header().exists("X-RateLimit-Remaining"))
            .andExpect(header().exists("X-RateLimit-Reset"))
            .andExpect(header().string("X-RateLimit-Limit", String.valueOf(limit)))
            .andExpect(header().string("X-RateLimit-Remaining", String.valueOf(limit - i - 1)))
            .andExpect(jsonPath("$.message").value("OK"));
        }

        // 21st request should be blocked
        mockMvc.perform(get("/api/general").with(request -> {
            request.setRemoteAddr(clientIp);
            return request;
        }))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists("Retry-After"))
        .andExpect(jsonPath("$.error").value("Too many requests"))
        .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
    }

    @Test
    void testIndependentLimitsPerEndpoint() throws Exception {
        String clientIp = "192.168.1.2";

        // Exhaust POST /api/submit
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/submit").with(request -> {
                request.setRemoteAddr(clientIp);
                return request;
            }))
            .andExpect(status().isOk());
        }

        // 6th POST /api/submit should be blocked
        mockMvc.perform(post("/api/submit").with(request -> {
            request.setRemoteAddr(clientIp);
            return request;
        }))
        .andExpect(status().isTooManyRequests());

        // GET /api/general should still be available for the same IP
        mockMvc.perform(get("/api/general").with(request -> {
            request.setRemoteAddr(clientIp);
            return request;
        }))
        .andExpect(status().isOk())
        .andExpect(header().string("X-RateLimit-Remaining", "19"));
    }

    @Test
    void testDifferentClientsIndependentCounters() throws Exception {
        String client1 = "10.0.0.1";
        String client2 = "10.0.0.2";

        // Exhaust GET /api/submit for client1
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/submit").header("X-API-Key", client1))
            .andExpect(status().isOk());
        }

        // 6th for client1 should fail
        mockMvc.perform(post("/api/submit").header("X-API-Key", client1))
        .andExpect(status().isTooManyRequests());

        // client2 should still be able to call it
        mockMvc.perform(post("/api/submit").header("X-API-Key", client2))
        .andExpect(status().isOk())
        .andExpect(header().string("X-RateLimit-Remaining", "4"));
    }

    @Test
    void testMissingClientIdentificationReturns400() throws Exception {
        mockMvc.perform(get("/api/general").with(request -> {
            // Spring's MockHttpServletRequest defaults remoteAddr to 127.0.0.1, set it to null to simulate missing
            request.setRemoteAddr(null);
            return request;
        }))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Missing client identification"));
    }
}
