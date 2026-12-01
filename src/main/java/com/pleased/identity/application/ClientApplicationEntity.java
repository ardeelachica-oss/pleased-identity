package com.pleased.identity.application;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "client_application")
class ClientApplicationEntity {

    @Id
    private String id;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(nullable = false)
    private String name;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ClientApplicationEntity() {
    }

    ClientApplicationEntity(ClientApplication application, Instant createdAt) {
        this.id = application.id();
        this.workspaceId = application.workspaceId();
        this.name = application.name();
        this.createdAt = createdAt;
    }

    ClientApplication toDomain() {
        return new ClientApplication(id, workspaceId, name);
    }
}
