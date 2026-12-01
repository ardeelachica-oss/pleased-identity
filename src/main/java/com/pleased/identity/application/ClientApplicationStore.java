package com.pleased.identity.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

@Component
public class ClientApplicationStore {

    private final ClientApplicationRepository repository;

    public ClientApplicationStore(ClientApplicationRepository repository) {
        this.repository = repository;
    }

    public ClientApplication register(String workspaceId, String name) {
        ClientApplication application = new ClientApplication(UUID.randomUUID().toString(), workspaceId, name);
        repository.save(new ClientApplicationEntity(application, Instant.now()));
        return application;
    }

    public Optional<ClientApplication> find(String id) {
        return repository.findById(id).map(ClientApplicationEntity::toDomain);
    }

    public Optional<ClientApplication> findByName(String workspaceId, String name) {
        return repository.findFirstByWorkspaceIdAndName(workspaceId, name).map(ClientApplicationEntity::toDomain);
    }
}
