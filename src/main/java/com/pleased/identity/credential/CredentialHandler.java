package com.pleased.identity.credential;

import java.util.Optional;
import java.util.Set;

import com.pleased.identity.application.ClientApplication;

public interface CredentialHandler {

    CredentialType type();

    boolean recognizes(String presented);

    IssuedCredential issue(ClientApplication application, Set<String> scopes);

    Optional<Credential> resolve(String presented);
}
