package com.pleased.identity.credential;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.pleased.identity.application.ClientApplication;

@Component
public class ApiKeyCredentialHandler implements CredentialHandler {

    private static final String PREFIX = "plsk";
    private static final String SEPARATOR = "_";

    private final CredentialStore store;

    public ApiKeyCredentialHandler(CredentialStore store) {
        this.store = store;
    }

    @Override
    public CredentialType type() {
        return CredentialType.API_KEY;
    }

    @Override
    public boolean recognizes(String presented) {
        return presented != null && presented.startsWith(PREFIX + SEPARATOR);
    }

    @Override
    public IssuedCredential issue(ClientApplication application, Set<String> scopes) {
        String id = Secrets.newId();
        String secret = Secrets.newSecret();
        Credential credential = new Credential(id, type(), application.id(), application.workspaceId(),
                Set.copyOf(scopes), Secrets.hash(secret), Instant.now(), null);
        store.save(credential);
        return new IssuedCredential(credential, String.join(SEPARATOR, PREFIX, id, secret));
    }

    @Override
    public Optional<Credential> resolve(String presented) {
        String[] parts = presented.split(SEPARATOR, 3);
        if (parts.length != 3) {
            return Optional.empty();
        }
        return store.find(parts[1])
                .filter(credential -> credential.type() == type())
                .filter(credential -> Secrets.matches(parts[2], credential.secretHash()));
    }
}
