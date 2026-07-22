package com.chegg.ratelimiter.controller;

import com.chegg.ratelimiter.annotation.RateLimit;
import com.chegg.ratelimiter.dto.RateLimitResult;
import com.chegg.ratelimiter.dto.StatusResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    @RateLimit(limit = 20, windowSizeInSeconds = 60)
    @GetMapping("/general")
    public ResponseEntity<Map<String, String>> general() {
        return ResponseEntity.ok(Collections.singletonMap("message", "OK"));
    }

    @RateLimit(limit = 5, windowSizeInSeconds = 60)
    @PostMapping("/submit")
    public ResponseEntity<Map<String, String>> submit() {
        return ResponseEntity.ok(Collections.singletonMap("message", "OK"));
    }

    @RateLimit(limit = 60, windowSizeInSeconds = 60)
    @GetMapping("/status")
    public ResponseEntity<StatusResponse> status(HttpServletRequest request) {
        RateLimitResult result = (RateLimitResult) request.getAttribute("rateLimitResult");
        if (result != null) {
            return ResponseEntity.ok(new StatusResponse(
                    result.getLimit(),
                    result.getRemaining(),
                    result.getResetAt()
            ));
        }
        // Fallback if interceptor didn't set it (shouldn't happen)
        return ResponseEntity.ok(new StatusResponse(60, 60, 0));
    }
}
