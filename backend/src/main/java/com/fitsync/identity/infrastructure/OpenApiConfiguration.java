package com.fitsync.identity.infrastructure;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The automatically generated API documentation (NFR-11; specification, section 10): springdoc reads the controllers
 * and serves the OpenAPI description at {@code /v3/api-docs} and Swagger UI at {@code /swagger-ui.html}.
 * <p>
 * It lives in Identity because Identity owns authentication for the whole API: the documentation declares the JWT
 * bearer scheme, so Swagger UI shows an "Authorize" button where a token from {@code POST /api/v1/auth/login} is
 * pasted once and sent with every request tried from the page.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    static final String BEARER = "bearer-jwt";

    @Bean
    OpenAPI fitSyncOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FitSync API")
                        .version("v1")
                        .description("Workout and nutrition tracking: clients, coaches and admins. Log in with "
                                + "POST /api/v1/auth/login, then use the access token with \"Authorize\"."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
