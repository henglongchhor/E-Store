package org.example.user.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.ResourceNotFoundException;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserResolver {

    private final UserRepository userRepository;

    public User resolve(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AuthenticationCredentialsNotFoundException("Authentication is required");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt jwt) {
            String subject = jwt.getSubject();
            if (subject == null || subject.isBlank()) {
                throw new AuthenticationCredentialsNotFoundException("JWT subject is required");
            }
            return userRepository.findByKeycloakId(subject)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "User profile has not been initialized"));
        }

        if (!(authentication instanceof UsernamePasswordAuthenticationToken)
                || !(principal instanceof UserDetails userDetails)) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Unsupported authenticated principal type");
        }
        String username = userDetails.getUsername();
        return userRepository.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", username));
    }
}
