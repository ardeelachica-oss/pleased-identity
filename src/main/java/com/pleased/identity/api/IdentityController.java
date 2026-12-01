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
import io.swagger.v3.oas.annotations.tags.Tag;

import com.pleased.identity.application.ClientApplication;
import com.pleased.identity.application.ClientApplicationStore;
import com.pleased.identity.credential.Credential;
import com.pleased.identity.credential.CredentialService;
import com.pleased.identity.credential.CredentialType;
import com.pleased.identity.credential.IssuedCredential;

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
    @Operation(summary = "Register a client application under a tenant (workspace)")
    @ResponseStatus(HttpStatus.CREATED)
    public ClientApplication registerApplication(@RequestBody RegisterApplicationRequest request) {
        return applications.register(request.workspaceId(), request.name());
    }

    @PostMapping("/client-applications/{applicationId}/credentials")
    @Operation(summary = "Issue a credential; the full value is returned once")
    @ResponseStatus(HttpStatus.CREATED)
    public IssuedCredentialResponse issueCredential(@PathVariable String applicationId,
            @RequestBody IssueCredentialRequest request) {
        ClientApplication application = applications.find(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown client application"));
        IssuedCredential issued = credentials.issue(application, request.typeOrDefault(), request.scopes());
        log.info("issued: credentialId={} type={} clientApplicationId={} workspaceId={}", issued.credential().id(),
                issued.credential().type(), application.id(), application.workspaceId());
        return IssuedCredentialResponse.from(issued);
    }

    @PostMapping("/credentials/validate")
    @Operation(summary = "Validate a presented credential (called by the gateway authorizer)")
    public ValidationResponse validate(@RequestBody ValidateRequest request) {
        ValidationResponse response = credentials.validate(request.credential())
                .map(ValidationResponse::active)
                .orElse(ValidationResponse.INACTIVE);
        log.info("validate: active={} credentialId={} workspaceId={} type={}",
                response.active(), response.credentialId(), response.workspaceId(), response.type());
        return response;
    }

    @DeleteMapping("/credentials/{credentialId}")
    @Operation(summary = "Revoke a credential")
    public ResponseEntity<Void> revoke(@PathVariable String credentialId) {
        boolean revoked = credentials.revoke(credentialId);
        log.info("revoke: credentialId={} found={}", credentialId, revoked);
        return revoked
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    public record RegisterApplicationRequest(String workspaceId, String name) {
    }

    public record IssueCredentialRequest(CredentialType type, Set<String> scopes) {
        CredentialType typeOrDefault() {
            return type == null ? CredentialType.API_KEY : type;
        }
    }

    public record IssuedCredentialResponse(String credentialId, CredentialType type, String clientApplicationId,
            String workspaceId, Set<String> scopes, String credential) {
        static IssuedCredentialResponse from(IssuedCredential issued) {
            Credential c = issued.credential();
            return new IssuedCredentialResponse(c.id(), c.type(), c.clientApplicationId(), c.workspaceId(),
                    c.scopes(), issued.plaintext());
        }
    }

    public record ValidateRequest(String credential) {
    }

    public record ValidationResponse(boolean active, String workspaceId, String clientApplicationId,
            String credentialId, CredentialType type, Set<String> scopes) {
        static final ValidationResponse INACTIVE = new ValidationResponse(false, null, null, null, null, Set.of());

        static ValidationResponse active(Credential c) {
            return new ValidationResponse(true, c.workspaceId(), c.clientApplicationId(), c.id(), c.type(), c.scopes());
        }
    }
}
