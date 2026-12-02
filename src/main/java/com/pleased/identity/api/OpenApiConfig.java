package com.pleased.identity.api;

import java.util.List;
import java.util.Map;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;

@Configuration
public class OpenApiConfig {

    private static final String INTERNAL_KEY_SCHEME = "internalKey";
    private static final String CLIENT_BASIC_SCHEME = "clientBasic";
    private static final String OAUTH_TAG = "OAuth";
    private static final String JSON = "application/json";
    private static final String FORM = "application/x-www-form-urlencoded";

    @Bean
    OpenAPI identityOpenApi() {
        SecurityScheme internalKey = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name("X-Internal-Key")
                .description("Shared key for the gateway authorizer and PoC admins (identity.internal-key)");
        SecurityScheme clientBasic = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("basic")
                .description("OAuth client: username = credentialId (client_id), password = credential "
                        + "(client_secret), both from issuing an OAUTH_CLIENT_SECRET credential");
        return new OpenAPI()
                .info(new Info()
                        .title("pleased-identity (PoC)")
                        .version("0.0.1")
                        .description("Issues and validates client-application credentials. API keys first."))
                .components(new Components()
                        .addSecuritySchemes(INTERNAL_KEY_SCHEME, internalKey)
                        .addSecuritySchemes(CLIENT_BASIC_SCHEME, clientBasic))
                .addSecurityItem(new SecurityRequirement().addList(INTERNAL_KEY_SCHEME));
    }

    // Spring Authorization Server serves these from a filter, so springdoc cannot see them; only the two the
    // PoC uses (client credentials) are documented.
    @Bean
    OpenApiCustomizer oauthEndpoints() {
        return openApi -> openApi
                .addTagsItem(new Tag().name(OAUTH_TAG).description("Spring Authorization Server, client credentials only"))
                .path("/oauth2/token", new PathItem().post(tokenOperation()))
                .path("/oauth2/jwks", new PathItem().get(jwksOperation()));
    }

    private Operation tokenOperation() {
        ObjectSchema form = new ObjectSchema();
        form.addProperty("grant_type", new StringSchema()._enum(List.of("client_credentials")))
                .addProperty("scope", new StringSchema().description("Space-separated; must be a subset of the "
                        + "credential's scopes").example("ticket.read ticket.create"))
                .addRequiredItem("grant_type");
        return new Operation()
                .addTagsItem(OAUTH_TAG)
                .summary("Get an access token (OAuth client credentials)")
                .description("Authenticate with HTTP Basic (client_id:client_secret). Request scopes explicitly: "
                        + "without `scope` the token has none and the gateway refuses it (403). The token is an "
                        + "RS256 JWT with iss, aud, workspace_id, client_application_id and scope. Through the "
                        + "gateway: POST /_aws/execute-api/pleased-poc/poc/oauth2/token.")
                .security(List.of(new SecurityRequirement().addList(CLIENT_BASIC_SCHEME)))
                .requestBody(new RequestBody().required(true).content(new Content().addMediaType(FORM,
                        new MediaType().schema(form).addExamples("Client credentials, two scopes", example(
                                Map.of("grant_type", "client_credentials", "scope", "ticket.read ticket.create"))))))
                .responses(new ApiResponses()
                        .addApiResponse("200", jsonResponse("Token issued", "Token issued", Map.of(
                                "access_token", "eyJraWQiOiI0ZjFjIiwiYWxnIjoiUlMyNTYifQ.eyJ3b3Jrc3BhY2VfaWQiOiJwbGVhc2VkLXRlY2gtdGVhbSJ9.c2lnbmF0dXJl",
                                "scope", "ticket.read ticket.create",
                                "token_type", "Bearer",
                                "expires_in", 299)))
                        .addApiResponse("400", jsonResponse("Scope not granted to this client", "invalid_scope",
                                Map.of("error", "invalid_scope")))
                        .addApiResponse("401", jsonResponse("Wrong client_id or client_secret", "invalid_client",
                                Map.of("error", "invalid_client"))));
    }

    private Operation jwksOperation() {
        return new Operation()
                .addTagsItem(OAUTH_TAG)
                .summary("Public keys (JWKS) for verifying access tokens; called by the gateway authorizer")
                .description("The key is generated at startup, so a restart changes the kid.")
                .security(List.of())
                .responses(new ApiResponses().addApiResponse("200", jsonResponse("Current signing keys", "JWKS",
                        Map.of("keys", List.of(Map.of(
                                "kty", "RSA",
                                "e", "AQAB",
                                "kid", "4f1c2b7e-9a3d-4e6f-8b1a-2c5d7e9f0a1b",
                                "n", "xGOr-H7A-PWG3v0..."))))));
    }

    private ApiResponse jsonResponse(String description, String exampleName, Object value) {
        return new ApiResponse().description(description)
                .content(new Content().addMediaType(JSON, new MediaType().addExamples(exampleName, example(value))));
    }

    private Example example(Object value) {
        return new Example().value(value);
    }
}
