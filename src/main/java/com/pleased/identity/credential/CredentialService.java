package com.pleased.identity.credential;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.pleased.identity.application.ClientApplication;

@Service
public class CredentialService {

    private final List<CredentialHandler> handlers;
    private final CredentialStore store;

    public CredentialService(List<CredentialHandler> handlers, CredentialStore store) {
        this.handlers = handlers;
        this.store = store;
    }

    public IssuedCredential issue(ClientApplication application, CredentialType type, Set<String> scopes) {
        return handlerFor(type).issue(application, scopes);
    }

    public Optional<Credential> validate(String presented) {
        return handlers.stream()
                .filter(handler -> handler.recognizes(presented))
                .findFirst()
                .flatMap(handler -> handler.resolve(presented))
                .filter(Credential::isActive);
    }

    public boolean revoke(String credentialId) {
        return store.find(credentialId)
                .map(credential -> {
                    store.save(credential.revoke());
                    return true;
                })
                .orElse(false);
    }

    private CredentialHandler handlerFor(CredentialType type) {
        return handlers.stream()
                .filter(handler -> handler.type() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported credential type: " + type));
    }
}
