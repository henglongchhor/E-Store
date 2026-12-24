package org.example.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    @Bean
    public OpenApiCustomizer protectedOperationsSecurity() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().forEach((path, pathItem) ->
                    pathItem.readOperationsMap().forEach((method, operation) -> {
                        if (!isPublicOperation(path, method)) {
                            operation.addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
                        }
                    }));
        };
    }

    private boolean isPublicOperation(String path, PathItem.HttpMethod method) {
        if (path.equals("/api/v1/auth") || path.startsWith("/api/v1/auth/")
                || path.equals("/api/v1/users/register")) {
            return true;
        }

        if (method != PathItem.HttpMethod.GET) {
            return false;
        }

        return isPathOrDescendant(path, "/api/v1/products")
                || isPathOrDescendant(path, "/api/v1/categories")
                || isPathOrDescendant(path, "/api/v1/brands")
                || path.equals("/api/v1/promotions/active")
                || path.equals("/api/v1/promotions/validate");
    }

    private boolean isPathOrDescendant(String path, String publicPath) {
        return path.equals(publicPath) || path.startsWith(publicPath + "/");
    }
}
