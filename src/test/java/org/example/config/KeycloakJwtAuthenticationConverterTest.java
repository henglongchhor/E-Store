package org.example.config;

import org.junit.jupiter.api.Test;
import org.example.auth.service.JwtService;
import org.example.user.entity.User;
import org.example.user.entity.UserStatus;
import org.example.user.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KeycloakJwtAuthenticationConverterTest {

    @Test
    void mapsKeycloakRealmRolesAndScopesToSpringAuthorities() {
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.findByKeycloakId("user-123")).thenReturn(Optional.empty());
        var converter = new SecurityConfig(mock(JwtService.class)).jwtAuthenticationConverter(userRepository);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("user-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("scope", "openid profile")
                .claim("realm_access", Map.of("roles", List.of("USER", "ADMIN")))
                .build();

        var authentication = converter.convert(jwt);

        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER")));
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("SCOPE_openid")));
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("SCOPE_profile")));
    }

    @Test
    void removesAuthoritiesForSuspendedKeycloakProfiles() {
        UserRepository userRepository = mock(UserRepository.class);
        User suspendedUser = new User();
        suspendedUser.setStatus(UserStatus.SUSPENDED);
        when(userRepository.findByKeycloakId("user-123")).thenReturn(Optional.of(suspendedUser));

        var converter = new SecurityConfig(mock(JwtService.class)).jwtAuthenticationConverter(userRepository);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("user-123")
                .claim("realm_access", Map.of("roles", List.of("USER", "ADMIN")))
                .build();

        var authentication = converter.convert(jwt);

        assertFalse(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER")));
        assertFalse(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }
}
