package com.pleased.identity.application;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface ClientApplicationRepository extends JpaRepository<ClientApplicationEntity, String> {

    Optional<ClientApplicationEntity> findFirstByWorkspaceIdAndName(String workspaceId, String name);
}
