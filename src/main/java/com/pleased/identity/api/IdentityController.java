package com.pleased.identity.api;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.pleased.identity.application.ClientApplication;
import com.pleased.identity.application.ClientApplicationStore;
import com.pleased.identity.credential.Credential;
import com.pleased.identity.credential.CredentialService;
import com.pleased.identity.credential.CredentialType;
import com.pleased.identity.credential.IssuedCredential;
import com.pleased.identity.credential.ScopeCatalogue;

@RestController
@RequestMapping("/api/v1/i")
@Tag(name = "Identity", description = "Client applications and their credentials")
public class IdentityController {

    private static final Logger log = LoggerFactory.getLogger(IdentityController.class);

    private final ClientApplicationStore applications;
    private final CredentialService credentials;

    public IdentityController(ClientApplicationStore applications, CredentialService credentials) {
        this.applications = applications;
        this.credentials = credentials;
    }

    @PostMapping("/client-applications")
    @Operation(summary = "Register a client application under a tenant (workspace)",
            description = "A client application is one integration (Zapier, Activepieces, a customer script) "
                    + "inside one workspace. Issue its credentials with the endpoint below.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
                    examples = @ExampleObject(name = "Zapier in the demo workspace",
                            value = IdentityApiExamples.REGISTER_APPLICATION_REQUEST))),
            responses = {
                @ApiResponse(responseCode = "201", description = "Registered", content = @Content(
                        examples = @ExampleObject(value = IdentityApiExamples.REGISTER_APPLICATION_RESPONSE))),
                @ApiResponse(responseCode = "401", description = "X-Internal-Key missing or wrong (empty body)",
                        content = @Content)
            })
    @ResponseStatus(HttpStatus.CREATED)
    public ClientApplication registerApplication(@RequestBody RegisterApplicationRequest request) {
        return applications.register(request.workspaceId(), request.name());
    }

    @PostMapping("/client-applications/{applicationId}/credentials")
    @Operation(summary = "Issue a credential; the full value is returned once",
            description = "API_KEY (default when type is omitted): the client sends `credential` as "
                    + "`Authorization: Bearer plsk_...`. OAUTH_CLIENT_SECRET: the client exchanges "
                    + "`credentialId` (client_id) and `credential` (client_secret) at POST /oauth2/token. "
                    + "Only a hash is stored, so the value cannot be shown again.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
                    examples = {
                        @ExampleObject(name = "API key", value = IdentityApiExamples.ISSUE_API_KEY_REQUEST),
                        @ExampleObject(name = "OAuth client (client credentials)",
                                value = IdentityApiExamples.ISSUE_OAUTH_CLIENT_REQUEST)
                    })),
            responses = {
                @ApiResponse(responseCode = "201", description = "Issued", content = @Content(examples = {
                    @ExampleObject(name = "API key", value = IdentityApiExamples.ISSUE_API_KEY_RESPONSE),
                    @ExampleObject(name = "OAuth client (client credentials)",
                            value = IdentityApiExamples.ISSUE_OAUTH_CLIENT_RESPONSE)
                })),
                @ApiResponse(responseCode = "400", description = "A scope is not in the catalogue "
                        + "(ticket.read, ticket.create, webhook.manage)", content = @Content),
                @ApiResponse(responseCode = "401", description = "X-Internal-Key missing or wrong (empty body)",
                        content = @Content),
                @ApiResponse(responseCode = "404", description = "Unknown client application", content = @Content(
                        examples = @ExampleObject(value = IdentityApiExamples.ERROR_NOT_FOUND)))
            })
    @ResponseStatus(HttpStatus.CREATED)
    public IssuedCredentialResponse issueCredential(
            @Parameter(description = "id returned by POST /client-applications",
                    example = IdentityApiExamples.APPLICATION_ID) @PathVariable String applicationId,
            @RequestBody IssueCredentialRequest request) {
        ClientApplication application = applications.find(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown client application"));
        validateScopes(request.scopes());
        IssuedCredential issued = credentials.issue(application, request.typeOrDefault(), request.scopes());
        log.info("issued: credentialId={} type={} clientApplicationId={} workspaceId={}", issued.credential().id(),
                issued.credential().type(), application.id(), application.workspaceId());
        return IssuedCredentialResponse.from(issued);
    }

    @PostMapping("/credentials/validate")
    @Operation(summary = "Validate a presented credential (called by the gateway authorizer)",
            description = "Always 200. An unknown, tampered, revoked or non-API_KEY credential returns "
                    + "`active: false` with null fields, so callers cannot tell which case it was.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
                    examples = @ExampleObject(name = "API key from the Authorization header",
                            value = IdentityApiExamples.VALIDATE_REQUEST))),
            responses = {
                @ApiResponse(responseCode = "200", description = "Validation result", content = @Content(examples = {
                    @ExampleObject(name = "Active", value = IdentityApiExamples.VALIDATE_ACTIVE_RESPONSE),
                    @ExampleObject(name = "Inactive (unknown, tampered or revoked)",
                            value = IdentityApiExamples.VALIDATE_INACTIVE_RESPONSE)
                })),
                @ApiResponse(responseCode = "401", description = "X-Internal-Key missing or wrong (empty body)",
                        content = @Content)
            })
    public ValidationResponse validate(@RequestBody ValidateRequest request) {
        ValidationResponse response = credentials.validate(request.credential())
                .map(ValidationResponse::active)
                .orElse(ValidationResponse.INACTIVE);
        log.info("validate: active={} credentialId={} workspaceId={} type={}",
                response.active(), response.credentialId(), response.workspaceId(), response.type());
        return response;
    }

    @DeleteMapping("/credentials/{credentialId}")
    @Operation(summary = "Revoke a credential",
            description = "API keys stop working on the next call. JWTs already issued to a revoked OAuth "
                    + "client stay valid until they expire; it just cannot get new ones.",
            responses = {
                @ApiResponse(responseCode = "204", description = "Revoked"),
                @ApiResponse(responseCode = "401", description = "X-Internal-Key missing or wrong (empty body)",
                        content = @Content),
                @ApiResponse(responseCode = "404", description = "Unknown credential", content = @Content)
            })
    public ResponseEntity<Void> revoke(
            @Parameter(description = "credentialId returned when the credential was issued",
                    example = IdentityApiExamples.CREDENTIAL_ID) @PathVariable String credentialId) {
        boolean revoked = credentials.revoke(credentialId);
        log.info("revoke: credentialId={} found={}", credentialId, revoked);
        return revoked
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private static void validateScopes(Set<String> scopes) {
        Set<String> unsupported = ScopeCatalogue.unsupported(scopes);
        if (!unsupported.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported scopes: " + String.join(" ", unsupported));
        }
    }

    public record RegisterApplicationRequest(
            @Schema(description = "Tenant the application acts for; ends up in every token and X-Workspace-Id",
                    example = IdentityApiExamples.WORKSPACE_ID, requiredMode = Schema.RequiredMode.REQUIRED)
            String workspaceId,
            @Schema(description = "Human-readable name of the integration", example = "zapier",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            String name) {
    }

    public record IssueCredentialRequest(
            @Schema(description = "Credential type; API_KEY when omitted", example = "API_KEY")
            CredentialType type,
            @Schema(description = "Scopes the credential may use, from ticket.read, ticket.create, webhook.manage. "
                    + "A credential with no scopes is refused at the gateway (403)", example = "[\"ticket.read\", \"ticket.create\"]")
            Set<String> scopes) {
        CredentialType typeOrDefault() {
            return type == null ? CredentialType.API_KEY : type;
        }
    }

    public record IssuedCredentialResponse(
            @Schema(description = "Id of the credential; the client_id for OAUTH_CLIENT_SECRET",
                    example = IdentityApiExamples.CREDENTIAL_ID)
            String credentialId,
            @Schema(example = "API_KEY") CredentialType type,
            @Schema(example = IdentityApiExamples.APPLICATION_ID) String clientApplicationId,
            @Schema(example = IdentityApiExamples.WORKSPACE_ID) String workspaceId,
            @Schema(example = "[\"ticket.read\", \"ticket.create\"]") Set<String> scopes,
            @Schema(description = "Full secret, shown once: the API key (plsk_<credentialId>_<secret>) or the "
                    + "OAuth client_secret", example = IdentityApiExamples.API_KEY)
            String credential) {
        static IssuedCredentialResponse from(IssuedCredential issued) {
            Credential c = issued.credential();
            return new IssuedCredentialResponse(c.id(), c.type(), c.clientApplicationId(), c.workspaceId(),
                    c.scopes(), issued.plaintext());
        }
    }

    public record ValidateRequest(
            @Schema(description = "The value after `Bearer ` in the client's Authorization header",
                    example = IdentityApiExamples.API_KEY, requiredMode = Schema.RequiredMode.REQUIRED)
            String credential) {
    }

    public record ValidationResponse(
            @Schema(description = "false for unknown, tampered or revoked credentials; then all other fields "
                    + "are null or empty", example = "true")
            boolean active,
            @Schema(example = IdentityApiExamples.WORKSPACE_ID) String workspaceId,
            @Schema(example = IdentityApiExamples.APPLICATION_ID) String clientApplicationId,
            @Schema(example = IdentityApiExamples.CREDENTIAL_ID) String credentialId,
            @Schema(example = "API_KEY") CredentialType type,
            @Schema(example = "[\"ticket.read\", \"ticket.create\"]") Set<String> scopes) {
        static final ValidationResponse INACTIVE = new ValidationResponse(false, null, null, null, null, Set.of());

        static ValidationResponse active(Credential c) {
            return new ValidationResponse(true, c.workspaceId(), c.clientApplicationId(), c.id(), c.type(), c.scopes());
        }
    }
}
