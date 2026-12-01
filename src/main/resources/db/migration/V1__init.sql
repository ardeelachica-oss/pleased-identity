CREATE TABLE client_application (
    id           VARCHAR(36)  NOT NULL,
    workspace_id VARCHAR(100) NOT NULL,
    name         VARCHAR(100) NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_client_application_workspace (workspace_id, name)
);

CREATE TABLE credential (
    id                    VARCHAR(64)   NOT NULL,
    type                  VARCHAR(40)   NOT NULL,
    client_application_id VARCHAR(36)   NOT NULL,
    workspace_id          VARCHAR(100)  NOT NULL,
    scopes                VARCHAR(1000) NOT NULL,
    secret_hash           VARCHAR(64)   NOT NULL,
    created_at            DATETIME(6)   NOT NULL,
    revoked_at            DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_credential_client_application
        FOREIGN KEY (client_application_id) REFERENCES client_application (id),
    INDEX idx_credential_client_application (client_application_id)
);
