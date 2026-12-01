package com.pleased.identity.credential;

import java.time.Instant;
import java.util.Set;

public record Credential(
        String id,
        CredentialType type,
        String clientApplicationId,
        String workspaceId,
        Set<String> scopes,
        String secretHash,
        Instant createdAt,
        Instant revokedAt) {

    public boolean isActive() {
        return revokedAt == null;
    }

    public Credential revoke() {
        return new Credential(id, type, clientApplicationId, workspaceId, scopes, secretHash, createdAt, Instant.now());
    }
}
