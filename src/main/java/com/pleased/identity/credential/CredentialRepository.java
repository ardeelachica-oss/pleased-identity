package com.pleased.identity.credential;

import org.springframework.data.jpa.repository.JpaRepository;

interface CredentialRepository extends JpaRepository<CredentialEntity, String> {
}
