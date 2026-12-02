package com.pleased.identity.user;

public record StubUser(String id, String email, String workspaceId, Role role) {

    public enum Role {
        ADMIN,
        AGENT
    }

    public String authority() {
        return "ROLE_" + role.name();
    }
}
