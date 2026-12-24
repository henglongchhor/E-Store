package org.example.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigCorsTest {

    private final SecurityConfig config = new SecurityConfig(null);

    @Test
    void corsUsesOnlyConfiguredOriginsAndDoesNotAllowCredentials() {
        CorsConfigurationSource source = config.corsConfigurationSource("https://app.example, https://admin.example");
        CorsConfiguration cors = source.getCorsConfiguration(
                new MockHttpServletRequest("GET", "/api/v1/users/me"));

        assertEquals(java.util.List.of("https://app.example", "https://admin.example"), cors.getAllowedOrigins());
        assertFalse(cors.getAllowCredentials());
    }

    @Test
    void corsRejectsWildcardOrigins() {
        assertThrows(IllegalArgumentException.class, () -> config.corsConfigurationSource("*"));
    }
}
