package org.example.user.service;

import org.example.common.exception.ResourceNotFoundException;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CurrentUserResolverTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final CurrentUserResolver resolver = new CurrentUserResolver(userRepository);

    @Test
    void resolvesKeycloakPrincipalBySubjectRatherThanEmailClaim() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("keycloak-subject")
                .claim("email", "customer@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        JwtAuthenticationToken authentication = authenticated(jwt);
        User localUser = new User();
        localUser.setKeycloakId("keycloak-subject");
        localUser.setEmail("customer@example.com");
        when(userRepository.findByKeycloakId("keycloak-subject")).thenReturn(Optional.of(localUser));

        assertSame(localUser, resolver.resolve(authentication));
        verify(userRepository).findByKeycloakId("keycloak-subject");
        verify(userRepository, never()).findByEmailIgnoreCase("keycloak-subject");
    }

    @Test
    void doesNotFallBackToEmailWhenKeycloakProfileIsMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("unlinked-subject")
                .claim("email", "legacy@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        when(userRepository.findByKeycloakId("unlinked-subject")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> resolver.resolve(authenticated(jwt)));
    }

    @Test
    void resolvesLegacyLocalPrincipalByUsernameEmail() {
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("legacy@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .build();
        var authentication = new UsernamePasswordAuthenticationToken(
                principal, null, AuthorityUtils.createAuthorityList("ROLE_USER"));
        User localUser = new User();
        localUser.setEmail("legacy@example.com");
        when(userRepository.findByEmailIgnoreCase("legacy@example.com")).thenReturn(Optional.of(localUser));

        assertSame(localUser, resolver.resolve(authentication));
        verify(userRepository).findByEmailIgnoreCase("legacy@example.com");
    }

    private JwtAuthenticationToken authenticated(Jwt jwt) {
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt);
        authentication.setAuthenticated(true);
        return authentication;
    }
}
