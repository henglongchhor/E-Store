package org.example.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductionSecurityGuardTest {

    private static final String ISSUER = "https://keycloak.example/realms/estore-realm";

    @Test
    void productionProfileRejectsDisabledSecurity() {
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(false, ISSUER, "estore-api", ""));
    }

    @Test
    void productionProfileAcceptsEnabledSecurity() {
        assertDoesNotThrow(() -> new ProductionSecurityGuard(
                true, ISSUER, "estore-api", "https://app.example"));
    }

    @Test
    void productionProfileRejectsMissingOrNonHttpsIssuer() {
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, "", "estore-api", ""));
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, "http://localhost:8180/realms/estore-realm",
                        "estore-api", ""));
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, "https://localhost/realms/estore-realm",
                        "estore-api", ""));
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, "https://127.0.0.1/realms/estore-realm",
                        "estore-api", ""));
    }

    @Test
    void productionProfileRejectsMissingAudience() {
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, ISSUER, "", ""));
    }

    @Test
    void productionProfileRejectsNonHttpsCorsOrigins() {
        assertThrows(IllegalStateException.class,
                () -> new ProductionSecurityGuard(true, ISSUER, "estore-api", "http://localhost:3000"));
    }
}
