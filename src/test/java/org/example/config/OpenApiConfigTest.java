package org.example.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void configuresHttpBearerJwtScheme() {
        var scheme = config.openAPI().getComponents().getSecuritySchemes().get("bearerAuth");

        assertEquals("http", scheme.getType().toString().toLowerCase());
        assertEquals("bearer", scheme.getScheme());
        assertEquals("JWT", scheme.getBearerFormat());
    }

    @Test
    void requiresBearerAuthenticationOnlyForProtectedOperations() {
        Operation protectedOperation = new Operation();
        Operation publicProductRead = new Operation();
        Operation publicProductWrite = new Operation();
        Operation publicPromotionRead = new Operation();
        Operation protectedPromotionRead = new Operation();
        Operation authOperation = new Operation();

        OpenAPI openApi = new OpenAPI().paths(new Paths()
                .addPathItem("/api/v1/cart/me", new PathItem().get(protectedOperation))
                .addPathItem("/api/v1/products", new PathItem()
                        .get(publicProductRead)
                        .post(publicProductWrite))
                .addPathItem("/api/v1/promotions/active", new PathItem().get(publicPromotionRead))
                .addPathItem("/api/v1/promotions", new PathItem().get(protectedPromotionRead))
                .addPathItem("/api/v1/auth/login", new PathItem().post(authOperation)));

        config.protectedOperationsSecurity().customise(openApi);

        assertTrue(protectedOperation.getSecurity().get(0).containsKey("bearerAuth"));
        assertTrue(publicProductWrite.getSecurity().get(0).containsKey("bearerAuth"));
        assertTrue(protectedPromotionRead.getSecurity().get(0).containsKey("bearerAuth"));
        assertFalse(publicProductRead.getSecurity() != null);
        assertFalse(publicPromotionRead.getSecurity() != null);
        assertFalse(authOperation.getSecurity() != null);
    }
}
