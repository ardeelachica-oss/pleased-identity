package com.pleased.identity.credential;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.pleased.identity.application.ClientApplication;

@Component
public class OAuthClientSecretHandler implements CredentialHandler {

    private final CredentialStore store;

    public OAuthClientSecretHandler(CredentialStore store) {
        this.store = store;
    }

    @Override
    public CredentialType type() {
        return CredentialType.OAUTH_CLIENT_SECRET;
    }

    @Override
    public boolean recognizes(String presented) {
        return false;
    }

    @Override
    public IssuedCredential issue(ClientApplication application, Set<String> scopes) {
        String secret = Secrets.newSecret();
        Credential credential = new Credential(Secrets.newId(), type(), application.id(), application.workspaceId(),
                Set.copyOf(scopes), Secrets.hash(secret), Instant.now(), null);
        store.save(credential);
        return new IssuedCredential(credential, secret);
    }

    @Override
    public Optional<Credential> resolve(String presented) {
        return Optional.empty();
    }
}
