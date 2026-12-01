package com.pleased.identity.credential;

import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "credential")
class CredentialEntity {

    private static final String SCOPE_SEPARATOR = " ";

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CredentialType type;

    @Column(name = "client_application_id", nullable = false)
    private String clientApplicationId;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(nullable = false)
    private String scopes;

    @Column(name = "secret_hash", nullable = false)
    private String secretHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected CredentialEntity() {
    }

    CredentialEntity(Credential credential) {
        this.id = credential.id();
        this.type = credential.type();
        this.clientApplicationId = credential.clientApplicationId();
        this.workspaceId = credential.workspaceId();
        this.scopes = String.join(SCOPE_SEPARATOR, credential.scopes());
        this.secretHash = credential.secretHash();
        this.createdAt = credential.createdAt();
        this.revokedAt = credential.revokedAt();
    }

    Credential toDomain() {
        return new Credential(id, type, clientApplicationId, workspaceId, scopeSet(), secretHash, createdAt, revokedAt);
    }

    private Set<String> scopeSet() {
        return Arrays.stream(scopes.split(SCOPE_SEPARATOR))
                .filter(scope -> !scope.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }
}
