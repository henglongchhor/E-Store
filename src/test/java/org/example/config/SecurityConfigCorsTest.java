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
        assertEquals(java.util.List.of("Authorization", "Content-Type", "Accept", "Idempotency-Key"),
                cors.getAllowedHeaders());
        assertFalse(cors.getAllowCredentials());
    }

    @Test
    void corsRejectsWildcardOrigins() {
        assertThrows(IllegalArgumentException.class, () -> config.corsConfigurationSource("*"));
    }

    @Test
    void legacyUserDetailsServiceRejectsKeycloakUsersWithoutLocalPassword() {
        var userRepository = org.mockito.Mockito.mock(org.example.user.repository.UserRepository.class);
        var keycloakUser = new org.example.user.entity.User();
        keycloakUser.setEmail("kc@example.com");
        keycloakUser.setKeycloakId("kc-sub");
        keycloakUser.setPassword(null);
        org.mockito.Mockito.when(userRepository.findByEmailIgnoreCase("kc@example.com"))
                .thenReturn(java.util.Optional.of(keycloakUser));

        var userDetailsService = config.userDetailsService(userRepository);

        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("kc@example.com"));
    }
}
