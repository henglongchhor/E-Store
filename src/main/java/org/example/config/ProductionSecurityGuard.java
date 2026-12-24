package org.example.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
@Profile("prod")
public class ProductionSecurityGuard {

    public ProductionSecurityGuard(
            @Value("${estore.security.enabled:true}") boolean securityEnabled,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuerUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.audiences:}") String audience,
            @Value("${estore.cors.allowed-origins:}") String allowedOrigins) {
        if (!securityEnabled) {
            throw new IllegalStateException(
                    "estore.security.enabled must be true when the prod profile is active");
        }
        URI issuer = URI.create(issuerUri);
        String issuerHost = issuer.getHost();
        if (!"https".equalsIgnoreCase(issuer.getScheme())
                || issuerHost == null
                || issuerHost.isBlank()
                || issuerHost.equalsIgnoreCase("localhost")
                || issuerHost.toLowerCase(java.util.Locale.ROOT).endsWith(".localhost")
                || issuerHost.equals("127.0.0.1")
                || issuerHost.equals("::1")
                || issuerHost.equals("0.0.0.0")) {
            throw new IllegalStateException(
                    "A public HTTPS Keycloak issuer URI must be configured in the prod profile");
        }
        if (audience.isBlank()) {
            throw new IllegalStateException("A Keycloak API audience must be configured in the prod profile");
        }
        boolean hasNonHttpsOrigin = java.util.Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .anyMatch(origin -> !origin.toLowerCase(java.util.Locale.ROOT).startsWith("https://"));
        if (hasNonHttpsOrigin) {
            throw new IllegalStateException("CORS origins must use HTTPS in the prod profile");
        }
    }
}
