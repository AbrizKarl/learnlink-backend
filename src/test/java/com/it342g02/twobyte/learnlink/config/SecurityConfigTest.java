package com.it342g02.twobyte.learnlink.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigTest {

    @Test
    void corsAllowsConfiguredDevelopmentOriginsWithCredentials() {
        CorsConfigurationSource source = new SecurityConfig()
                .corsConfigurationSource("http://localhost:5173,https://android-preview.example");
        HttpServletRequest request = new MockHttpServletRequest("GET", "/auth/api/me");
        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertEquals(
                List.of("http://localhost:5173", "https://android-preview.example"),
                configuration.getAllowedOrigins());
        assertTrue(configuration.getAllowCredentials());
    }
}
