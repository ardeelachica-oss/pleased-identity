package com.pleased.identity.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String INTERNAL_KEY_SCHEME = "internalKey";

    @Bean
    OpenAPI identityOpenApi() {
        SecurityScheme internalKey = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name("X-Internal-Key")
                .description("Shared key for the gateway authorizer and PoC admins (identity.internal-key)");
        return new OpenAPI()
                .info(new Info()
                        .title("pleased-identity (PoC)")
                        .version("0.0.1")
                        .description("Issues and validates client-application credentials. API keys first."))
                .components(new Components().addSecuritySchemes(INTERNAL_KEY_SCHEME, internalKey))
                .addSecurityItem(new SecurityRequirement().addList(INTERNAL_KEY_SCHEME));
    }
}
