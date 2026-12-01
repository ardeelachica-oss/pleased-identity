package com.pleased.identity.credential;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
public class CredentialStore {

    private final CredentialRepository repository;

    public CredentialStore(CredentialRepository repository) {
        this.repository = repository;
    }

    public void save(Credential credential) {
        repository.save(new CredentialEntity(credential));
    }

    public Optional<Credential> find(String id) {
        return repository.findById(id).map(CredentialEntity::toDomain);
    }
}
